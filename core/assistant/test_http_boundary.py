import unittest
from datetime import datetime, timezone

from chat_service import PegasusChatService
from context_builder import KnowledgeContextBuilder
from http_boundary import PegasusChatEndpoint
from knowledge import KnowledgeIndex, KnowledgeSource
from team_pipeline import PegasusTeam, Specialist


class FakeProvider:
    def __init__(self, answer):
        self.answer = answer
        self.calls = 0

    def reply(self, messages):
        self.calls += 1
        return self.answer


class PegasusChatEndpointTests(unittest.TestCase):
    def setUp(self):
        self.provider = FakeProvider("Respuesta segura")
        team = PegasusTeam(
            {"model": self.provider},
            (Specialist("analyst", "model", "Analiza PEGADOS."),),
            synthesis_provider="model",
        )
        index = KnowledgeIndex((
            KnowledgeSource(
                source_id="api", title="CORE API", project="PEGADOS",
                content="Private API binds to localhost.",
                updated_at=datetime(2026, 12, 23, tzinfo=timezone.utc),
                reference="core/system-server/server.py",
            ),
        ))
        service = PegasusChatService(
            team, KnowledgeContextBuilder(index),
            founder_authorizer=lambda founder: founder == "owner",
        )
        self.endpoint = PegasusChatEndpoint(service)

    def send(self, body, founder="owner", content_type="application/json"):
        return self.endpoint.handle(
            founder_id=founder, content_type=content_type, body=body
        )

    def test_valid_founder_request_returns_one_answer(self):
        status, payload = self.send(b'{"message":"Revisa el CORE"}')
        self.assertEqual(status, 200)
        self.assertEqual(payload["answer"], "Respuesta segura")
        self.assertEqual(payload["contributors"], ["analyst"])
        self.assertTrue(payload["evidenceFound"])
        self.assertEqual(self.provider.calls, 2)  # specialist + synthesis

    def test_unauthorized_identity_never_calls_model(self):
        status, payload = self.send(b'{"message":"status"}', founder="intruder")
        self.assertEqual(status, 403)
        self.assertEqual(payload["error"], "founder_authentication_required")
        self.assertEqual(self.provider.calls, 0)

    def test_rejects_wrong_content_type_and_oversized_body(self):
        self.assertEqual(self.send(b'{"message":"x"}', content_type="text/plain")[0], 415)
        self.assertEqual(self.send(b"x" * 16385)[0], 413)
        self.assertEqual(self.provider.calls, 0)

    def test_rejects_duplicate_or_extra_json_fields(self):
        self.assertEqual(self.send(b'{"message":"a","message":"b"}')[0], 400)
        self.assertEqual(self.send(b'{"message":"a","founder_id":"owner"}')[0], 400)
        self.assertEqual(self.provider.calls, 0)

    def test_rejects_non_object_and_empty_message(self):
        self.assertEqual(self.send(b'[]')[0], 400)
        self.assertEqual(self.send(b'{"message":"  "}')[0], 400)
        self.assertEqual(self.provider.calls, 0)


if __name__ == "__main__":
    unittest.main()
