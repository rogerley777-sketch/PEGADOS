"""PEGADOS assistant safety boundary.

Policy/audit foundation for the future PEGADOS agent. No AI provider or OS commands.
"""
from __future__ import annotations
from dataclasses import dataclass
from enum import IntEnum
import hashlib, json, sqlite3, time
from typing import Any, Callable, Mapping

class Risk(IntEnum):
    READ_ONLY = 0
    CHANGE = 1
    CRITICAL = 2

@dataclass(frozen=True)
class ToolSpec:
    name: str
    description: str
    risk: Risk
    handler: Callable[[Mapping[str, Any]], Mapping[str, Any]]

@dataclass(frozen=True)
class Approval:
    tool_name: str
    arguments_sha256: str
    approved_by: str
    expires_at: float
    approval_id: str

class ToolDenied(PermissionError):
    pass

def arguments_digest(arguments: Mapping[str, Any]) -> str:
    canonical = json.dumps(arguments, sort_keys=True, separators=(",", ":"), ensure_ascii=False)
    return hashlib.sha256(canonical.encode("utf-8")).hexdigest()

class AuditStore:
    """Append-only event log for agent tool decisions and outcomes."""
    def __init__(self, connection: sqlite3.Connection | None = None):
        self.db = connection or sqlite3.connect(":memory:")
        self.db.row_factory = sqlite3.Row
        self.db.execute("""CREATE TABLE IF NOT EXISTS agent_audit (
            id INTEGER PRIMARY KEY AUTOINCREMENT, created_at REAL NOT NULL,
            tool_name TEXT NOT NULL, risk TEXT NOT NULL, decision TEXT NOT NULL,
            actor TEXT NOT NULL, arguments_sha256 TEXT NOT NULL, detail TEXT NOT NULL)""")
        self.db.execute("CREATE TABLE IF NOT EXISTS consumed_approvals (approval_id TEXT PRIMARY KEY, consumed_at REAL NOT NULL)")
        self.db.commit()

    def consume_approval(self, approval_id: str) -> bool:
        try:
            with self.db:
                self.db.execute("INSERT INTO consumed_approvals (approval_id, consumed_at) VALUES (?, ?)",
                                (approval_id, time.time()))
            return True
        except sqlite3.IntegrityError:
            return False

    def record(self, *, tool_name: str, risk: Risk, decision: str,
               actor: str, digest: str, detail: str) -> None:
        self.db.execute("""INSERT INTO agent_audit
            (created_at, tool_name, risk, decision, actor, arguments_sha256, detail)
            VALUES (?, ?, ?, ?, ?, ?, ?)""",
            (time.time(), tool_name, risk.name.lower(), decision, actor, digest, detail[:500]))
        self.db.commit()

    def events(self) -> list[dict[str, Any]]:
        return [dict(row) for row in self.db.execute(
            "SELECT * FROM agent_audit ORDER BY id").fetchall()]

class AgentToolbox:
    """Allowlisted tool executor; mutating tools require exact, unexpired approval."""
    def __init__(self, tools: list[ToolSpec], audit: AuditStore | None = None):
        names = [tool.name for tool in tools]
        if len(names) != len(set(names)):
            raise ValueError("duplicate_tool_name")
        self.tools = {tool.name: tool for tool in tools}
        self.audit = audit or AuditStore()

    def invoke(self, name: str, arguments: Mapping[str, Any], *,
               actor: str = "founder", approval: Approval | None = None) -> Mapping[str, Any]:
        tool = self.tools.get(name)
        if tool is None:
            raise ToolDenied("tool_not_allowlisted")
        digest = arguments_digest(arguments)
        if tool.risk == Risk.CRITICAL:
            self.audit.record(tool_name=name, risk=tool.risk, decision="denied",
                actor=actor, digest=digest, detail="critical_action_not_enabled")
            raise ToolDenied("critical_action_not_enabled")
        if tool.risk == Risk.CHANGE:
            valid = (approval is not None and approval.tool_name == name
                and approval.arguments_sha256 == digest and approval.approved_by == actor
                and approval.expires_at > time.time() and bool(approval.approval_id))
            if valid:
                valid = self.audit.consume_approval(approval.approval_id)
            if not valid:
                self.audit.record(tool_name=name, risk=tool.risk, decision="approval_required",
                    actor=actor, digest=digest, detail="exact_approval_missing_or_invalid")
                raise ToolDenied("explicit_approval_required")
        self.audit.record(tool_name=name, risk=tool.risk, decision="allowed",
            actor=actor, digest=digest, detail="tool_invocation_started")
        try:
            result = tool.handler(arguments)
            if not isinstance(result, Mapping):
                raise TypeError("tool_result_must_be_mapping")
        except Exception as exc:
            self.audit.record(tool_name=name, risk=tool.risk, decision="error",
                actor=actor, digest=digest, detail=type(exc).__name__)
            raise
        self.audit.record(tool_name=name, risk=tool.risk, decision="completed",
            actor=actor, digest=digest, detail="tool_invocation_completed")
        return result
