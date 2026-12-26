import unittest
from datetime import datetime, timezone

from knowledge_catalog import build_pegados_index


class PegadosKnowledgeCatalogTests(unittest.TestCase):
    def test_catalog_contains_only_curated_pegados_sources(self):
        index = build_pegados_index()
        self.assertEqual(set(index.sources), {
            "agent-architecture", "deployment-readiness", "agent-runtime-policy"
        })
        self.assertTrue(all(source.project == "PEGADOS" for source in index.sources.values()))

    def test_retrieval_exposes_deployment_fact_and_source(self):
        index = build_pegados_index()
        hits = index.search("VPS DNS TLS production", now=datetime(2026, 12, 22, tzinfo=timezone.utc))
        self.assertTrue(hits)
        self.assertEqual(hits[0].source_id, "deployment-readiness")
        self.assertEqual(hits[0].reference, "core/system-server/DEPLOYMENT-READINESS.md")
        self.assertIn("No VPS", hits[0].excerpt)

    def test_retrieval_exposes_critical_action_policy(self):
        index = build_pegados_index()
        hits = index.search("CRITICAL actions blocked", now=datetime(2026, 12, 22, tzinfo=timezone.utc))
        self.assertTrue(any(hit.source_id == "agent-runtime-policy" for hit in hits))


if __name__ == "__main__":
    unittest.main()
