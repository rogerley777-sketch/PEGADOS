"""Strict transport boundary for PEGASUS IA chat requests.

The HTTP server must authenticate the founder and enforce transport framing
before calling this adapter. No client-supplied identity or provider secret is
accepted here.
"""
from __future__ import annotations

import json
from typing import Any

from chat_service import PegasusChatService


def _unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError("duplicate_json_key")
        result[key] = value
    return result


class PegasusChatEndpoint:
    def __init__(self, service: PegasusChatService, *, max_body_bytes: int = 16384):
        if not 512 <= max_body_bytes <= 65536:
            raise ValueError("body_limit_out_of_range")
        self.service = service
        self.max_body_bytes = max_body_bytes

    def handle(self, *, founder_id: str, content_type: str, body: bytes) -> tuple[int, dict[str, Any]]:
        """Return an HTTP status and JSON-safe payload for an authenticated caller."""
        if content_type.split(";", 1)[0].strip().lower() != "application/json":
            return 415, {"error": "application_json_required"}
        if not isinstance(body, bytes):
            return 400, {"error": "bytes_body_required"}
        if len(body) > self.max_body_bytes:
            return 413, {"error": "body_too_large"}
        if not body:
            return 400, {"error": "empty_body"}
        try:
            payload = json.loads(body.decode("utf-8"), object_pairs_hook=_unique_object)
        except (UnicodeDecodeError, json.JSONDecodeError, ValueError):
            return 400, {"error": "invalid_json"}
        if not isinstance(payload, dict):
            return 400, {"error": "json_object_required"}
        if set(payload) != {"message"} or not isinstance(payload.get("message"), str):
            return 400, {"error": "message_field_required"}
        try:
            reply = self.service.ask(founder_id=founder_id, message=payload["message"])
        except PermissionError:
            return 403, {"error": "founder_authentication_required"}
        except ValueError as exc:
            code = str(exc)
            if code not in {"message_required", "message_too_large"}:
                code = "invalid_message"
            return 400, {"error": code}
        return 200, {
            "answer": reply.answer,
            "contributors": list(reply.contributors),
            "evidenceFound": reply.evidence_found,
        }
