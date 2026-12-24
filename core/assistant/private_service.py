"""Private PEGASUS service construction; secrets are read only at runtime."""
from __future__ import annotations

import hmac
import os

from chat_service import PegasusChatService
from context_builder import KnowledgeContextBuilder
from http_boundary import PegasusChatEndpoint
from knowledge_catalog import build_pegados_index
from model_adapter import ModelConfig, OpenAICompatibleChat, ProviderError
from team_pipeline import PegasusTeam, Specialist


class FounderTokenAuthenticator:
    """Dedicated server-side founder credential, never the CORE read token."""

    def __init__(self, expected_token: str):
        if len(expected_token) < 40:
            raise ValueError("pegasus_founder_token_too_short")
        self._expected = expected_token.encode("utf-8")

    def authenticate(self, supplied_token: str) -> bool:
        if not isinstance(supplied_token, str):
            return False
        return hmac.compare_digest(supplied_token.encode("utf-8"), self._expected)


def build_private_pegasus_endpoint() -> tuple[PegasusChatEndpoint, FounderTokenAuthenticator]:
    founder_token = os.environ.get("PEGADOS_PEGASUS_FOUNDER_TOKEN", "")
    authenticator = FounderTokenAuthenticator(founder_token)
    provider = OpenAICompatibleChat(ModelConfig.from_env())
    team = PegasusTeam(
        {"primary": provider},
        (
            Specialist(
                "technical_reviewer",
                "primary",
                "Review PEGADOS technical facts, security boundaries, and uncertainty.",
            ),
        ),
        synthesis_provider="primary",
    )
    service = PegasusChatService(
        team,
        KnowledgeContextBuilder(build_pegados_index()),
        founder_authorizer=lambda founder_id: founder_id == "PEGADOS_OWNER",
    )
    return PegasusChatEndpoint(service), authenticator
