import unittest
from datetime import datetime, timezone

from chat_service import PegasusChatService
from context_builder import KnowledgeContextBuilder
from knowledge import KnowledgeIndex, KnowledgeSource
from team_pipeline import PegasusTeam, Specialist


class FakeProvider:
    def __init__(self, answer):
        self.answer = answer
        self.calls = []

    def reply(self, messages):
        self.calls.append(messages)
        return self.answer


class PegasusChatServiceTests(unittest.TestCase):
    def setUp(self):
        self.research = FakeProvider("Análisis técnico")
        self.synthesis = FakeProvider("Respuesta unificada PEGASUS")
        team = PegasusTeam(
            {"research": self.research, "synthesis": self.synthesis},
            (Specialist("analyst", "research", "Analiza evidencia."),),
            synthesis_provider="synthesis",
        )
        index = KnowledgeIndex((
            KnowledgeSource(
                source_id="core-api",
                title="PEGADOS CORE API",
                project="PEGADOS",
                content="The API binds to localhost only.",
                updated_at=datetime(2026, 12, 23, tzinfo=timezone.utc),
                reference="core/system-server/server.py",
            ),
        ))
        self.service = PegasusChatService(
            team, KnowledgeContextBuilder(index),
            founder_authorizer=lambda founder: founder == "founder-001",
        )

    def test_authorized_founder_gets_one_synthesized_answer(self):
        result = self.service.ask(founder_id="founder-001", message="Review CORE API")
        self.assertEqual(result.answer, "Respuesta unificada PEGASUS")
        self.assertEqual(result.contributors, ("analyst",))
        self.assertTrue(result.evidence_found)
        self.assertEqual(len(self.research.calls), 1)
        self.assertEqual(len(self.synthesis.calls), 1)

    def test_rejects_unauthenticated_founder_before_model_call(self):
        with self.assertRaises(PermissionError):
            self.service.ask(founder_id="unknown", message="status")
        self.assertEqual(self.research.calls, [])
        self.assertEqual(self.synthesis.calls, [])

    def test_rejects_empty_or_oversized_message(self):
        with self.assertRaises(ValueError):
            self.service.ask(founder_id="founder-001", message=" ")
        with self.assertRaises(ValueError):
            self.service.ask(founder_id="founder-001", message="x" * 8001)
        self.assertEqual(self.research.calls, [])

    def test_request_limit_is_validated(self):
        with self.assertRaises(ValueError):
            PegasusChatService(
                self.service.team, self.service.context_builder,
                founder_authorizer=lambda _: True, max_request_chars=20,
            )


if __name__ == "__main__":
    unittest.main()
