import unittest
from datetime import datetime, timezone

from context_builder import KnowledgeContextBuilder
from knowledge import KnowledgeIndex, KnowledgeSource


class KnowledgeContextBuilderTests(unittest.TestCase):
    def setUp(self):
        self.now = datetime(2026, 12, 23, tzinfo=timezone.utc)
        self.index = KnowledgeIndex((
            KnowledgeSource(
                source_id="pegados-core-api",
                title="PEGADOS CORE API",
                project="PEGADOS",
                content="The local API binds to 127.0.0.1:8787 and is not public.",
                updated_at=self.now,
                reference="core/system-server/DEPLOYMENT-READINESS.md",
            ),
        ))
        self.builder = KnowledgeContextBuilder(self.index)

    def test_context_preserves_provenance_and_freshness(self):
        result = self.builder.build("CORE API port", now=self.now)
        self.assertTrue(result.has_evidence)
        self.assertEqual(len(result.sources), 1)
        self.assertIn("SOURCE: pegados-core-api", result.text)
        self.assertIn("DEPLOYMENT-READINESS.md", result.text)
        self.assertIn("CURRENT BY INDEX POLICY", result.text)

    def test_no_match_is_explicit_and_has_no_evidence(self):
        result = self.builder.build("unrelated topic", now=self.now)
        self.assertFalse(result.has_evidence)
        self.assertEqual(result.sources, ())
        self.assertIn("NO MATCHING VERIFIED", result.text)

    def test_stale_sources_are_flagged(self):
        result = self.builder.build(
            "CORE API",
            now=datetime(2027, 6, 1, tzinfo=timezone.utc),
        )
        self.assertIn("STALE — REQUIRE FRESH VERIFICATION", result.text)

    def test_context_size_is_bounded(self):
        builder = KnowledgeContextBuilder(self.index, max_chars=512)
        result = builder.build("CORE API", now=self.now)
        self.assertLessEqual(len(result.text), 512)

    def test_invalid_limit_is_rejected(self):
        with self.assertRaises(ValueError):
            KnowledgeContextBuilder(self.index, max_chars=100)


if __name__ == "__main__":
    unittest.main()
