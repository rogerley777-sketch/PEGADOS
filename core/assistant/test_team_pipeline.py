import unittest

from team_pipeline import PegasusTeam, Specialist
from model_adapter import ProviderError


class FakeProvider:
    def __init__(self, answer):
        self.answer = answer
        self.calls = []

    def reply(self, messages):
        self.calls.append(messages)
        return self.answer


class PegasusTeamTests(unittest.TestCase):
    def make_team(self):
        return {
            "research": FakeProvider("Hallazgo técnico"),
            "security": FakeProvider("Riesgo: falta autenticación"),
            "synthesis": FakeProvider("Resumen único para el fundador"),
        }

    def test_runs_specialists_then_returns_one_synthesis(self):
        providers = self.make_team()
        team = PegasusTeam(
            providers,
            (
                Specialist("analyst", "research", "Analiza hechos y documentación."),
                Specialist("security", "security", "Revisa riesgos y permisos."),
            ),
            synthesis_provider="synthesis",
        )
        result = team.run("Revisa el módulo", verified_context="Contexto verificado")
        self.assertEqual(result.answer, "Resumen único para el fundador")
        self.assertEqual(result.contributors, ("analyst", "security"))
        self.assertEqual(len(providers["research"].calls), 1)
        self.assertEqual(len(providers["security"].calls), 1)
        self.assertEqual(len(providers["synthesis"].calls), 1)

    def test_rejects_empty_or_oversized_request(self):
        providers = self.make_team()
        team = PegasusTeam(
            providers, (Specialist("analyst", "research", "Analiza."),),
            synthesis_provider="synthesis",
        )
        with self.assertRaises(ProviderError):
            team.run(" ")
        with self.assertRaises(ProviderError):
            team.run("x" * 12001)

    def test_rejects_missing_provider_or_duplicate_specialist(self):
        providers = self.make_team()
        with self.assertRaises(ValueError):
            PegasusTeam(
                providers,
                (Specialist("same", "research", "Analiza."),
                 Specialist("same", "security", "Revisa seguridad.")),
                synthesis_provider="synthesis",
            )
        with self.assertRaises(ValueError):
            PegasusTeam(
                providers, (Specialist("missing", "unknown", "Analiza."),),
                synthesis_provider="synthesis",
            )

    def test_synthesis_receives_findings_not_raw_provider_secrets(self):
        providers = self.make_team()
        team = PegasusTeam(
            providers, (Specialist("analyst", "research", "Analiza."),),
            synthesis_provider="synthesis",
        )
        team.run("consulta")
        content = providers["synthesis"].calls[0][1]["content"]
        self.assertIn("Hallazgo técnico", content)
        self.assertNotIn("test-secret", content)


if __name__ == "__main__":
    unittest.main()
