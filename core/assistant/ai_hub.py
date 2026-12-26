"""PEGASUS IA unified multi-provider intelligence hub for PEGADOS.

This routes one conversation through one selected model at a time. It does not
merge proprietary model weights or broadcast private context to every provider.
Provider adapters and credentials remain server-side.
"""
from __future__ import annotations

from dataclasses import dataclass
from typing import Mapping, Protocol

from model_adapter import ProviderError


class ChatProvider(Protocol):
    def reply(self, messages: list[dict[str, str]]) -> str: ...


@dataclass(frozen=True)
class Route:
    provider: str
    model_label: str
    purpose: str


class PegasusAIHub:
    """Single conversational brain with explicit task-to-provider routing."""

    def __init__(
        self,
        providers: Mapping[str, ChatProvider],
        routes: Mapping[str, str],
        *,
        default_task: str = "general",
    ):
        if not providers:
            raise ValueError("at_least_one_provider_required")
        if default_task not in routes:
            raise ValueError("default_task_route_required")
        for task, provider_name in routes.items():
            if not task.strip() or provider_name not in providers:
                raise ValueError("route_references_unavailable_provider")
        self._providers = dict(providers)
        self._routes = dict(routes)
        self._default_task = default_task

    @property
    def available_providers(self) -> tuple[str, ...]:
        return tuple(sorted(self._providers))

    def route_for(self, task: str | None = None) -> Route:
        selected_task = (task or self._default_task).strip().lower()
        provider_name = self._routes.get(selected_task)
        if provider_name is None:
            selected_task = self._default_task
            provider_name = self._routes[selected_task]
        return Route(provider_name, provider_name, selected_task)

    def reply(self, messages: list[dict[str, str]], *, task: str | None = None) -> str:
        route = self.route_for(task)
        # Deliberately single-provider: no hidden fan-out of founder/project context.
        return self._providers[route.provider].reply(messages)
