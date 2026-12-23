import json
import unittest
from urllib.parse import urlparse

from model_adapter import ModelConfig, OpenAICompatibleChat, ProviderError


class ModelAdapterTests(unittest.TestCase):
    def setUp(self):
        self.config = ModelConfig(
            "https://provider.example/v1", "model-test", "test-secret",
            timeout_seconds=12, max_output_tokens=500
        )

    def test_sends_bounded_request_to_configured_https_endpoint(self):
        observed = {}
        def transport(request, timeout):
            observed["url"] = request.full_url
            observed["auth"] = request.get_header("Authorization")
            observed["timeout"] = timeout
            observed["payload"] = json.loads(request.data.decode())
            return b'{"choices":[{"message":{"content":"Hola PEGADOS"}}]}'
        client = OpenAICompatibleChat(self.config, transport)
        answer = client.reply([{"role": "user", "content": "Estado CORE"}])
        self.assertEqual(answer, "Hola PEGADOS")
        self.assertEqual(observed["url"], "https://provider.example/v1/chat/completions")
        self.assertEqual(observed["auth"], "Bearer test-secret")
        self.assertEqual(observed["timeout"], 12)
        self.assertEqual(observed["payload"]["max_tokens"], 500)

    def test_rejects_invalid_roles_and_shapes(self):
        client = OpenAICompatibleChat(self.config, lambda *_: self.fail("network must not run"))
        with self.assertRaises(ProviderError):
            client.reply([{"role": "tool", "content": "run shell"}])
        with self.assertRaises(ProviderError):
            client.reply([{"role": "user", "content": "hi", "extra": "x"}])

    def test_rejects_oversized_conversation_before_transport(self):
        client = OpenAICompatibleChat(self.config, lambda *_: self.fail("network must not run"))
        with self.assertRaises(ProviderError):
            client.reply([{"role": "user", "content": "x" * 12001}])

    def test_rejects_invalid_provider_response(self):
        client = OpenAICompatibleChat(self.config, lambda *_: b'{"choices":[]}')
        with self.assertRaises(ProviderError):
            client.reply([{"role": "user", "content": "hello"}])

    def test_from_env_requires_credentials_and_https(self):
        import os
        from unittest.mock import patch
        with patch.dict(os.environ, {
            "PEGADOS_MODEL_ENDPOINT": "http://provider.example/v1",
            "PEGADOS_MODEL_NAME": "model",
            "PEGADOS_MODEL_API_KEY": "secret",
        }, clear=False):
            with self.assertRaises(ProviderError):
                ModelConfig.from_env()

    def test_response_size_is_bounded(self):
        client = OpenAICompatibleChat(self.config, lambda *_: b"x" * 1_000_001)
        with self.assertRaises(ProviderError):
            client.reply([{"role": "user", "content": "hello"}])


if __name__ == "__main__":
    unittest.main()
