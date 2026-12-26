"""PEGASUS IA request boundary for the private PEGADOS server.

This service is deliberately transport-agnostic. The HTTP layer must authenticate
the founder before calling it; it never accepts provider credentials from clients.
"""
from __future__ import annotations

from dataclasses import dataclass
from typing import Callable

from context_builder import KnowledgeContextBuilder
from team_pipeline import PegasusTeam


@dataclass(frozen=True)
class PegasusReply:
    answer: str
    contributors: tuple[str, ...]
    evidence_found: bool


class PegasusChatService:
    def __init__(
        self,
        team: PegasusTeam,
        context_builder: KnowledgeContextBuilder,
        *,
        founder_authorizer: Callable[[str], bool],
        max_request_chars: int = 8000,
    ):
        if not 256 <= max_request_chars <= 12000:
            raise ValueError("request_limit_out_of_range")
        self.team = team
        self.context_builder = context_builder
        self.founder_authorizer = founder_authorizer
        self.max_request_chars = max_request_chars

    def ask(self, *, founder_id: str, message: str) -> PegasusReply:
        if not founder_id or not self.founder_authorizer(founder_id):
            raise PermissionError("founder_authentication_required")
        if not isinstance(message, str) or not message.strip():
            raise ValueError("message_required")
        if len(message) > self.max_request_chars:
            raise ValueError("message_too_large")
        grounded = self.context_builder.build(message)
        result = self.team.run(message, verified_context=grounded.text)
        return PegasusReply(
            answer=result.answer,
            contributors=result.contributors,
            evidence_found=grounded.has_evidence,
        )
