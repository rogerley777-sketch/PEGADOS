"""Verified, provenance-aware PEGADOS project knowledge retrieval.

Only explicitly supplied PEGADOS documents are indexed. No network, filesystem scan,
model provider, or external project access is performed here.
"""
from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime, timezone
import re
from typing import Iterable


@dataclass(frozen=True)
class KnowledgeSource:
    source_id: str
    title: str
    project: str
    content: str
    updated_at: datetime
    reference: str


@dataclass(frozen=True)
class KnowledgeHit:
    source_id: str
    title: str
    reference: str
    updated_at: str
    freshness: str
    excerpt: str
    score: int


class KnowledgeIndex:
    """Small deterministic index; callers must provide trusted source records."""

    def __init__(self, sources: Iterable[KnowledgeSource], *, stale_after_days: int = 90):
        if stale_after_days < 1:
            raise ValueError("stale_after_days_must_be_positive")
        self.stale_after_days = stale_after_days
        self.sources: dict[str, KnowledgeSource] = {}
        for source in sources:
            if source.project != "PEGADOS":
                raise ValueError("source_outside_pegados_scope")
            if not source.source_id.strip() or not source.reference.strip():
                raise ValueError("source_id_and_reference_required")
            if source.source_id in self.sources:
                raise ValueError("duplicate_source_id")
            if source.updated_at.tzinfo is None:
                raise ValueError("updated_at_must_be_timezone_aware")
            self.sources[source.source_id] = source

    @staticmethod
    def _terms(value: str) -> set[str]:
        return {term for term in re.findall(r"[a-z0-9_]+", value.lower()) if len(term) > 1}

    def search(self, query: str, *, now: datetime | None = None, limit: int = 5) -> list[KnowledgeHit]:
        if not query.strip():
            return []
        if not 1 <= limit <= 20:
            raise ValueError("limit_out_of_range")
        current = now or datetime.now(timezone.utc)
        if current.tzinfo is None:
            raise ValueError("now_must_be_timezone_aware")
        terms = self._terms(query)
        hits: list[KnowledgeHit] = []
        for source in self.sources.values():
            body_terms = self._terms(source.title + " " + source.content)
            score = len(terms & body_terms)
            if score == 0:
                continue
            age_days = max(0, (current - source.updated_at).total_seconds() / 86400)
            freshness = "stale" if age_days > self.stale_after_days else "current"
            lines = source.content.splitlines()
            matching = [line.strip() for line in lines if terms & self._terms(line)]
            excerpt = " ".join(matching[:3])[:500] or source.content[:500]
            hits.append(KnowledgeHit(
                source_id=source.source_id, title=source.title, reference=source.reference,
                updated_at=source.updated_at.isoformat(), freshness=freshness,
                excerpt=excerpt, score=score))
        hits.sort(key=lambda hit: (-hit.score, hit.updated_at, hit.source_id), reverse=False)
        return hits[:limit]
