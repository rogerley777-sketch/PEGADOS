import unittest

from ai_hub import PegasusAIHub


class FakeProvider:
    def __init__(self, answer):
        self.answer = answer
        self.calls = 0
        self.last_messages = None

    def reply(self, messages):
        self.calls += 1
        self.last_messages = messages
        return self.answer


class PegasusAIHubTests(unittest.TestCase):
    def test_routes_general_chat_to_default_provider(self):
        primary = FakeProvider("respuesta central")
        specialist = FakeProvider("respuesta técnica")
        hub = PegasusAIHub(
            {"primary": primary, "technical": specialist},
            {"general": "primary", "diagnostics": "technical"},
        )
        self.assertEqual(hub.reply([{"role": "user", "content": "Hola"}]), "respuesta central")
        self.assertEqual(primary.calls, 1)
        self.assertEqual(specialist.calls, 0)

    def test_routes_specialist_task_to_selected_provider(self):
        primary = FakeProvider("general")
        specialist = FakeProvider("diagnóstico")
        hub = PegasusAIHub(
            {"primary": primary, "technical": specialist},
            {"general": "primary", "diagnostics": "technical"},
        )
        self.assertEqual(
            hub.reply([{"role": "user", "content": "revisa logs"}], task="diagnostics"),
            "diagnóstico",
        )
        self.assertEqual(specialist.calls, 1)
        self.assertEqual(primary.calls, 0)

    def test_unknown_task_uses_general_route(self):
        primary = FakeProvider("general")
        specialist = FakeProvider("technical")
        hub = PegasusAIHub(
            {"primary": primary, "technical": specialist},
            {"general": "primary", "diagnostics": "technical"},
        )
        self.assertEqual(hub.route_for("unknown").provider, "primary")

    def test_does_not_broadcast_conversation_to_all_providers(self):
        providers = {"a": FakeProvider("A"), "b": FakeProvider("B")}
        hub = PegasusAIHub(providers, {"general": "a", "diagnostics": "b"})
        hub.reply([{"role": "user", "content": "private project context"}])
        self.assertEqual(providers["a"].calls, 1)
        self.assertEqual(providers["b"].calls, 0)

    def test_rejects_missing_route_provider(self):
        with self.assertRaises(ValueError):
            PegasusAIHub({"a": FakeProvider("A")}, {"general": "missing"})

    def test_rejects_missing_default_task(self):
        with self.assertRaises(ValueError):
            PegasusAIHub({"a": FakeProvider("A")}, {"diagnostics": "a"})


if __name__ == "__main__":
    unittest.main()
