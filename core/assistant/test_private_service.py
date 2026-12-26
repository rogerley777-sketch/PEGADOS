import unittest

from private_service import FounderTokenAuthenticator


class FounderTokenAuthenticatorTests(unittest.TestCase):
    def test_rejects_short_configured_token(self):
        with self.assertRaisesRegex(ValueError, "pegasus_founder_token_too_short"):
            FounderTokenAuthenticator("too-short")

    def test_accepts_exact_dedicated_token(self):
        token = "pegados-founder-" + ("x" * 40)
        authenticator = FounderTokenAuthenticator(token)
        self.assertTrue(authenticator.authenticate(token))

    def test_rejects_wrong_token(self):
        authenticator = FounderTokenAuthenticator("pegados-founder-" + ("x" * 40))
        self.assertFalse(authenticator.authenticate("read-token-" + ("r" * 40)))

    def test_rejects_non_string_token(self):
        authenticator = FounderTokenAuthenticator("pegados-founder-" + ("x" * 40))
        self.assertFalse(authenticator.authenticate(None))
        self.assertFalse(authenticator.authenticate(123))


if __name__ == "__main__":
    unittest.main()
