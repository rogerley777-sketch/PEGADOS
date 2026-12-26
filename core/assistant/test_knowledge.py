import unittest
from datetime import datetime, timedelta, timezone
from knowledge import KnowledgeIndex, KnowledgeSource


class KnowledgeIndexTests(unittest.TestCase):
    def setUp(self):
        now = datetime(2026, 12, 22, tzinfo=timezone.utc)
        self.now = now
        self.index = KnowledgeIndex([
            KnowledgeSource("arch", "Agent architecture", "PEGADOS",
                "PEGADOS CORE uses a read only tool policy. Critical actions remain blocked.",
                now - timedelta(days=2), "core/assistant/AGENT-ARCHITECTURE.md"),
            KnowledgeSource("old", "Old backup notes", "PEGADOS",
                "Backup retention and restore verification are documented.",
                now - timedelta(days=120), "core/system-server/DEPLOYMENT-READINESS.md"),
        ], stale_after_days=90)

    def test_search_returns_provenance(self):
        hits = self.index.search("critical actions", now=self.now)
        self.assertEqual(hits[0].source_id, "arch")
        self.assertEqual(hits[0].reference, "core/assistant/AGENT-ARCHITECTURE.md")
        self.assertIn("Critical actions", hits[0].excerpt)

    def test_stale_sources_are_flagged(self):
        hits = self.index.search("backup retention", now=self.now)
        self.assertEqual(hits[0].freshness, "stale")

    def test_out_of_scope_sources_rejected(self):
        source = KnowledgeSource("x", "Other", "OTHER", "text", self.now, "other.md")
        with self.assertRaises(ValueError):
            KnowledgeIndex([source])

    def test_naive_timestamps_rejected(self):
        source = KnowledgeSource("x", "Bad time", "PEGADOS", "text",
                                 datetime(2026, 1, 1), "doc.md")
        with self.assertRaises(ValueError):
            KnowledgeIndex([source])

    def test_empty_query_returns_no_results(self):
        self.assertEqual(self.index.search("   ", now=self.now), [])

    def test_duplicate_ids_rejected(self):
        source = KnowledgeSource("same", "A", "PEGADOS", "one", self.now, "a.md")
        other = KnowledgeSource("same", "B", "PEGADOS", "two", self.now, "b.md")
        with self.assertRaises(ValueError):
            KnowledgeIndex([source, other])


if __name__ == "__main__":
    unittest.main()
