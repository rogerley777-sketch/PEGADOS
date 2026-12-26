"""Server-side OpenAI-compatible chat adapter for PEGADOS CORE.

No credentials or provider calls are made at import time. The API key must exist
only in the private server environment. Tests inject a transport and never use
the network.
"""
from __future__ import annotations

from dataclasses import dataclass
import json
import os
from typing import Callable
from urllib.error import URLError
from urllib.parse import urlparse
from urllib.request import Request, urlopen


class ProviderError(RuntimeError):
    """Safe, non-secret-bearing provider failure."""


@dataclass(frozen=True)
class ModelConfig:
    endpoint: str
    model: str
    api_key: str
    timeout_seconds: float = 30.0
    max_output_tokens: int = 1200

    @classmethod
    def from_env(cls) -> "ModelConfig":
        endpoint = os.environ.get("PEGADOS_MODEL_ENDPOINT", "").strip()
        model = os.environ.get("PEGADOS_MODEL_NAME", "").strip()
        api_key = os.environ.get("PEGADOS_MODEL_API_KEY", "")
        if not endpoint or not model or not api_key:
            raise ProviderError("model_provider_not_configured")
        parsed = urlparse(endpoint)
        if parsed.scheme != "https" or not parsed.netloc or parsed.username or parsed.password:
            raise ProviderError("model_endpoint_must_be_https")
        if parsed.query or parsed.fragment:
            raise ProviderError("model_endpoint_query_not_allowed")
        try:
            timeout = float(os.environ.get("PEGADOS_MODEL_TIMEOUT_SECONDS", "30"))
            max_tokens = int(os.environ.get("PEGADOS_MODEL_MAX_OUTPUT_TOKENS", "1200"))
        except ValueError as exc:
            raise ProviderError("invalid_model_limits") from exc
        if not 1 <= timeout <= 90 or not 64 <= max_tokens <= 4096:
            raise ProviderError("model_limits_out_of_range")
        return cls(endpoint.rstrip("/"), model, api_key, timeout, max_tokens)


class OpenAICompatibleChat:
    """Minimal bounded chat-completions client; caller owns auth and rate limits."""

    def __init__(self, config: ModelConfig,
                 transport: Callable[[Request, float], bytes] | None = None):
        self.config = config
        self.transport = transport or self._https_transport

    @staticmethod
    def _https_transport(request: Request, timeout: float) -> bytes:
        with urlopen(request, timeout=timeout) as response:
            if response.status != 200:
                raise ProviderError("model_provider_http_error")
            return response.read(1_000_001)

    def reply(self, messages: list[dict[str, str]]) -> str:
        if not isinstance(messages, list) or not messages or len(messages) > 32:
            raise ProviderError("invalid_message_count")
        normalized = []
        total_chars = 0
        for item in messages:
            if not isinstance(item, dict) or set(item) != {"role", "content"}:
                raise ProviderError("invalid_message_shape")
            role, content = item["role"], item["content"]
            if role not in {"system", "user", "assistant"} or not isinstance(content, str):
                raise ProviderError("invalid_message")
            if len(content) > 12000:
                raise ProviderError("message_too_large")
            total_chars += len(content)
            normalized.append({"role": role, "content": content})
        if total_chars > 48000:
            raise ProviderError("conversation_too_large")

        body = json.dumps({
            "model": self.config.model,
            "messages": normalized,
            "max_tokens": self.config.max_output_tokens,
            "stream": False,
        }, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
        request = Request(
            self.config.endpoint + "/chat/completions",
            data=body,
            headers={
                "Authorization": "Bearer " + self.config.api_key,
                "Content-Type": "application/json",
                "Accept": "application/json",
            },
            method="POST",
        )
        try:
            raw = self.transport(request, self.config.timeout_seconds)
        except ProviderError:
            raise
        except (OSError, URLError, TimeoutError) as exc:
            raise ProviderError("model_provider_unavailable") from exc
        if len(raw) > 1_000_000:
            raise ProviderError("model_response_too_large")
        try:
            payload = json.loads(raw.decode("utf-8"))
            answer = payload["choices"][0]["message"]["content"]
        except (UnicodeDecodeError, json.JSONDecodeError, KeyError, IndexError, TypeError) as exc:
            raise ProviderError("invalid_model_response") from exc
        if not isinstance(answer, str) or not answer.strip() or len(answer) > 24000:
            raise ProviderError("invalid_model_answer")
        return answer.strip()
