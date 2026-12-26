"""Curated PEGADOS-only knowledge sources with explicit provenance.

This catalog is intentionally small and hand-maintained. It does not crawl the
repository or treat arbitrary files as trusted context.
"""
from datetime import datetime, timezone

from knowledge import KnowledgeIndex, KnowledgeSource

CATALOG_UPDATED_AT = datetime(2026, 12, 22, tzinfo=timezone.utc)

SOURCES = (
    KnowledgeSource(
        source_id="agent-architecture",
        title="PEGADOS CORE agent architecture",
        project="PEGADOS",
        content=(
            "M0 is a local Python policy foundation only. It is not connected to an AI model, "
            "Android interface, VPS, or live infrastructure. M1 is verified project knowledge. "
            "M2 is model connection. M3 is authenticated founder chat UI. READ_ONLY tools may run "
            "without approval. CHANGE tools require exact, time-limited founder approval. "
            "CRITICAL actions are blocked by default. Provider credentials stay server-side."
        ),
        updated_at=CATALOG_UPDATED_AT,
        reference="core/assistant/AGENT-ARCHITECTURE.md",
    ),
    KnowledgeSource(
        source_id="deployment-readiness",
        title="PEGADOS CORE deployment readiness",
        project="PEGADOS",
        content=(
            "No VPS, DNS zone, TLS endpoint, or production server has been provisioned. "
            "The API must remain bound to 127.0.0.1:8787 and port 8787 must never be exposed "
            "to the public Internet. Provisioning, DNS, secrets, firewall changes and deployment "
            "have not been executed. The Android client must use only the read-only token. "
            "All seven domains remain pending until authenticated current evidence exists."
        ),
        updated_at=CATALOG_UPDATED_AT,
        reference="core/system-server/DEPLOYMENT-READINESS.md",
    ),
    KnowledgeSource(
        source_id="agent-runtime-policy",
        title="PEGADOS agent runtime policy",
        project="PEGADOS",
        content=(
            "The agent runtime has an explicit allowlist. READ_ONLY is permitted. CHANGE requires "
            "an exact argument digest, matching founder identity, expiry and single-use approval. "
            "CRITICAL actions and unknown tools are denied. Decisions and outcomes are written "
            "to an audit store. The default audit store is in-memory and is not production durable."
        ),
        updated_at=CATALOG_UPDATED_AT,
        reference="core/assistant/agent_runtime.py",
    ),
)


def build_pegados_index() -> KnowledgeIndex:
    """Return the curated index; source references travel with every search hit."""
    return KnowledgeIndex(SOURCES, stale_after_days=90)
