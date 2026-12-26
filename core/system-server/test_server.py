import importlib.util
import http.client
import json
import os
import socket
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path

TEMP = tempfile.TemporaryDirectory(prefix="pegados-core-test-")
os.environ["PEGADOS_CORE_READ_TOKEN"] = "read-" + ("r" * 48)
os.environ["PEGADOS_CONTROL_ADMIN_TOKEN"] = "admin-" + ("a" * 48)
os.environ["PEGADOS_CORE_DB"] = str(Path(TEMP.name) / "core-test.db")

MODULE_PATH = Path(__file__).with_name("server.py")
SPEC = importlib.util.spec_from_file_location("pegados_core_server", MODULE_PATH)
server = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(server)

class CoreApiTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        server.initialize()
        cls.httpd = server.BoundedThreadingHTTPServer(("127.0.0.1", 0), server.Handler, max_concurrent_requests=8)
        cls.thread = threading.Thread(target=cls.httpd.serve_forever, daemon=True)
        cls.thread.start()
        cls.base = "http://127.0.0.1:%d" % cls.httpd.server_address[1]

    @classmethod
    def tearDownClass(cls):
        cls.httpd.shutdown()
        cls.httpd.server_close()
        cls.thread.join(timeout=2)
        TEMP.cleanup()

    def setUp(self):
        with server.connect() as db:
            db.execute("UPDATE domains SET status='pending', source='not-configured', detail='Fuente propia pendiente de conectar', checked_at=NULL")
            db.execute("DELETE FROM events")
            db.commit()

    def request(self, path, token=None, method="GET", payload=None, extra_headers=None):
        data = None if payload is None else json.dumps(payload).encode("utf-8")
        headers = {}
        if token:
            headers["Authorization"] = "Bearer " + token
        if data is not None:
            headers["Content-Type"] = "application/json"
        if extra_headers:
            headers.update(extra_headers)
        req = urllib.request.Request(self.base + path, data=data, headers=headers, method=method)
        try:
            with urllib.request.urlopen(req, timeout=3) as response:
                return response.status, json.loads(response.read().decode("utf-8"))
        except urllib.error.HTTPError as error:
            return error.code, json.loads(error.read().decode("utf-8"))


    def test_sqlite_pilot_uses_wal_and_busy_timeout(self):
        with server.connect() as db:
            mode = db.execute("PRAGMA journal_mode").fetchone()[0]
            timeout = db.execute("PRAGMA busy_timeout").fetchone()[0]
        self.assertEqual(mode.lower(), "wal")
        self.assertEqual(timeout, 10000)

    def test_health_checks_persistent_database(self):
        code, payload = self.request("/health")
        self.assertEqual(code, 200)
        self.assertEqual(payload, {"status": "healthy"})


    def test_authenticated_api_responses_include_security_headers(self):
        connection = http.client.HTTPConnection(
            "127.0.0.1", self.httpd.server_address[1], timeout=3
        )
        connection.request(
            "GET", "/v1/core/events?limit=1",
            headers={"Authorization": "Bearer " + server.READ_TOKEN}
        )
        response = connection.getresponse()
        response.read()
        try:
            self.assertEqual(response.status, 200)
            self.assertEqual(response.getheader("Cache-Control"), "no-store")
            self.assertEqual(response.getheader("X-Content-Type-Options"), "nosniff")
            self.assertEqual(response.getheader("Referrer-Policy"), "no-referrer")
            self.assertIn("application/json", response.getheader("Content-Type"))
        finally:
            connection.close()

    def test_health_failure_does_not_disclose_internal_details(self):
        from unittest.mock import patch
        with patch.object(server, "connect", side_effect=server.sqlite3.Error("private database path")):
            code, payload = self.request("/health")
        self.assertEqual(code, 503)
        self.assertEqual(payload, {"status": "unhealthy"})

    def test_overview_requires_auth_and_reader_can_read(self):
        code, _ = self.request("/v1/core/overview")
        self.assertEqual(code, 401)
        code, payload = self.request("/v1/core/overview", server.READ_TOKEN)
        self.assertEqual(code, 200)
        self.assertEqual(len(payload["domains"]), 7)
        self.assertEqual(payload["summary"]["pending"], 3)
        self.assertEqual(payload["summary"]["online"], 3)
        self.assertEqual(payload["summary"]["degraded"], 1)
        metrics = payload["metrics"]
        self.assertGreaterEqual(metrics["uptimeMs"], 0)
        self.assertGreaterEqual(metrics["requestsObserved"], 1)
        self.assertIn("processRssBytes", metrics)
        self.assertIn("processPeakRssBytes", metrics)
        self.assertGreaterEqual(metrics["processRssBytes"], 0)
        self.assertGreaterEqual(metrics["processPeakRssBytes"], 0)

    def test_core_read_token_cannot_change_domain_state(self):
        code, _ = self.request(
            "/v1/core/domains/01/status", server.READ_TOKEN, "POST",
            {"status": "online", "source": "test", "detail": "should be denied"}
        )
        self.assertEqual(code, 401)

    def test_control_admin_can_record_verified_domain_state(self):
        code, payload = self.request(
            "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST",
            {"status": "online", "source": "unit-test", "detail": "test passed"}
        )
        self.assertEqual(code, 200)
        self.assertTrue(payload["updated"])
        code, overview = self.request("/v1/core/overview", server.READ_TOKEN)
        self.assertEqual(code, 200)
        self.assertEqual(overview["domains"][0]["status"], "online")


    def test_event_history_retention_is_bounded(self):
        from unittest.mock import patch
        with patch.object(server, "MAX_EVENT_ROWS", 2):
            for index in range(3):
                code, _ = self.request(
                    "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST",
                    {"status": "online", "source": "retention-test-%d" % index, "detail": "test"}
                )
                self.assertEqual(code, 200)
        with server.connect() as db:
            count = db.execute("SELECT COUNT(*) FROM events").fetchone()[0]
            latest = db.execute("SELECT source FROM events ORDER BY id DESC LIMIT 1").fetchone()[0]
        self.assertEqual(count, 2)
        self.assertEqual(latest, "retention-test-2")

    def test_authenticated_event_history_returns_admin_changes(self):
        code, _ = self.request(
            "/v1/core/domains/02/status", server.ADMIN_TOKEN, "POST",
            {"status": "degraded", "source": "unit-test", "detail": "limited capacity"}
        )
        self.assertEqual(code, 200)
        code, payload = self.request("/v1/core/events?limit=5", server.READ_TOKEN)
        self.assertEqual(code, 200)
        self.assertGreaterEqual(len(payload["events"]), 1)
        event = payload["events"][0]
        self.assertEqual(event["source"], "unit-test")
        self.assertEqual(event["previous_state"], "pending")
        self.assertEqual(event["state"], "degraded")
        self.assertEqual(event["actor_type"], "control-admin-credential")

    def test_admin_post_requires_json_content_type(self):
        req = urllib.request.Request(
            self.base + "/v1/core/domains/01/status",
            data=json.dumps({"status": "online", "source": "test"}).encode("utf-8"),
            headers={"Authorization": "Bearer " + server.ADMIN_TOKEN, "Content-Type": "text/plain"},
            method="POST",
        )
        try:
            urllib.request.urlopen(req, timeout=3)
            self.fail("Expected HTTP 415")
        except urllib.error.HTTPError as error:
            self.assertEqual(error.code, 415)
            self.assertEqual(json.loads(error.read().decode("utf-8"))["error"], "application_json_required")

    def test_admin_post_rejects_missing_content_length(self):
        parsed = __import__("urllib.parse", fromlist=["urlparse"]).urlparse(self.base)
        connection = http.client.HTTPConnection(parsed.hostname, parsed.port, timeout=3)
        connection.putrequest("POST", "/v1/core/domains/01/status")
        connection.putheader("Authorization", "Bearer " + server.ADMIN_TOKEN)
        connection.putheader("Content-Type", "application/json")
        connection.endheaders()
        response = connection.getresponse()
        payload = json.loads(response.read().decode("utf-8"))
        connection.close()
        self.assertEqual(response.status, 411)
        self.assertEqual(payload["error"], "content_length_required")



    def test_admin_post_rejects_oversized_body_without_writing(self):
        code, payload = self.request(
            "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST",
            {"status": "online", "source": "oversized-body", "detail": "x" * 5000}
        )
        self.assertEqual(code, 413)
        self.assertEqual(payload["error"], "body_too_large")
        with server.connect() as db:
            count = db.execute(
                "SELECT COUNT(*) FROM events WHERE source='oversized-body'"
            ).fetchone()[0]
        self.assertEqual(count, 0)

    def test_event_history_rejects_non_numeric_limit(self):
        code, payload = self.request("/v1/core/events?limit=abc", server.READ_TOKEN)
        self.assertEqual(code, 400)
        self.assertEqual(payload["error"], "invalid_limit")

    def test_event_history_limit_is_capped_at_one_hundred(self):
        with server.connect() as db:
            for index in range(105):
                db.execute(
                    "INSERT INTO events(domain_id,state,source,detail) VALUES('01','online',?,?)",
                    ("history-limit-%03d" % index, "test")
                )
            db.commit()
        code, payload = self.request("/v1/core/events?limit=999", server.READ_TOKEN)
        self.assertEqual(code, 200)
        self.assertEqual(len(payload["events"]), 100)

    def test_accepted_sockets_have_a_finite_timeout(self):
        limited = server.BoundedThreadingHTTPServer(
            ("127.0.0.1", 0), server.Handler, max_concurrent_requests=1
        )
        client = socket.create_connection(limited.server_address, timeout=3)
        accepted, _ = limited.get_request()
        try:
            self.assertEqual(accepted.gettimeout(), server.REQUEST_SOCKET_TIMEOUT_SECONDS)
        finally:
            accepted.close()
            client.close()
            limited.server_close()

    def test_overload_is_rejected_without_spawning_unbounded_threads(self):
        limited = server.BoundedThreadingHTTPServer(
            ("127.0.0.1", 0), server.Handler, max_concurrent_requests=1
        )
        limited._request_slots.acquire()
        thread = threading.Thread(target=limited.serve_forever, daemon=True)
        thread.start()
        try:
            connection = http.client.HTTPConnection(
                "127.0.0.1", limited.server_address[1], timeout=3
            )
            connection.request("GET", "/health")
            response = connection.getresponse()
            response.read()
            connection.close()
            self.assertEqual(response.status, 503)
            self.assertEqual(response.getheader("Retry-After"), "1")
        finally:
            limited._request_slots.release()
            limited.shutdown()
            limited.server_close()
            thread.join(timeout=2)

    def test_admin_post_rejects_non_string_metadata(self):
        invalid_payloads = [
            {"status": "online", "source": {"forged": "object"}},
            {"status": "online", "source": "unit-test", "detail": ["not", "text"]},
            {"status": "online", "source": "x" * 81},
            {"status": "online", "source": "unit-test", "detail": "x" * 501},
        ]
        for payload in invalid_payloads:
            with self.subTest(payload=payload):
                code, result = self.request(
                    "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST", payload
                )
                self.assertEqual(code, 400)
                self.assertEqual(result["error"], "invalid_status_or_metadata")

    def test_admin_post_rejects_duplicate_json_keys(self):
        raw = b'{"status":"online","status":"offline","source":"duplicate-key-test"}'
        req = urllib.request.Request(
            self.base + "/v1/core/domains/01/status",
            data=raw,
            headers={
                "Authorization": "Bearer " + server.ADMIN_TOKEN,
                "Content-Type": "application/json",
            },
            method="POST",
        )
        try:
            urllib.request.urlopen(req, timeout=3)
            self.fail("Expected HTTP 400")
        except urllib.error.HTTPError as error:
            self.assertEqual(error.code, 400)
            self.assertEqual(json.loads(error.read().decode("utf-8"))["error"], "invalid_json")
        with server.connect() as db:
            count = db.execute(
                "SELECT COUNT(*) FROM events WHERE source='duplicate-key-test'"
            ).fetchone()[0]
        self.assertEqual(count, 0)

    def test_admin_post_rejects_unexpected_json_fields(self):
        code, payload = self.request(
            "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST",
            {"status": "online", "source": "strict-fields", "operator": "forged"}
        )
        self.assertEqual(code, 400)
        self.assertEqual(payload["error"], "unexpected_json_field")

    def test_admin_post_rejects_non_object_json(self):
        data = json.dumps(["not", "an", "object"]).encode("utf-8")
        req = urllib.request.Request(
            self.base + "/v1/core/domains/01/status",
            data=data,
            headers={
                "Authorization": "Bearer " + server.ADMIN_TOKEN,
                "Content-Type": "application/json",
            },
            method="POST",
        )
        try:
            urllib.request.urlopen(req, timeout=3)
            self.fail("Expected HTTP 400")
        except urllib.error.HTTPError as error:
            self.assertEqual(error.code, 400)
            self.assertEqual(json.loads(error.read().decode("utf-8"))["error"], "json_object_required")

    def test_admin_idempotency_key_prevents_duplicate_audit_events(self):
        key = "retry-safe-request-0001"
        payload = {"status": "online", "source": "idempotency-test", "detail": "single action"}
        headers = {"Idempotency-Key": key}
        first = self.request(
            "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST", payload, headers
        )
        second = self.request(
            "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST", payload, headers
        )
        self.assertEqual(first, second)
        with server.connect() as db:
            count = db.execute(
                "SELECT COUNT(*) FROM events WHERE source='idempotency-test'"
            ).fetchone()[0]
        self.assertEqual(count, 1)

    def test_concurrent_admin_retries_create_only_one_audit_event(self):
        from concurrent.futures import ThreadPoolExecutor
        key = "concurrent-retry-request-0001"
        payload = {"status": "online", "source": "concurrent-idempotency-test", "detail": "same logical action"}
        headers = {"Idempotency-Key": key}
        with ThreadPoolExecutor(max_workers=2) as pool:
            futures = [
                pool.submit(
                    self.request, "/v1/core/domains/01/status",
                    server.ADMIN_TOKEN, "POST", payload, headers
                )
                for _ in range(2)
            ]
            results = [future.result(timeout=5) for future in futures]
        self.assertEqual(results[0], (200, {"updated": True, "domain": "01", "status": "online"}))
        self.assertEqual(results[1], results[0])
        with server.connect() as db:
            count = db.execute(
                "SELECT COUNT(*) FROM events WHERE source='concurrent-idempotency-test'"
            ).fetchone()[0]
        self.assertEqual(count, 1)

    def test_admin_idempotency_key_cannot_be_reused_for_different_payload(self):
        key = "retry-safe-request-0002"
        headers = {"Idempotency-Key": key}
        first = self.request(
            "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST",
            {"status": "online", "source": "first-request"}, headers
        )
        second = self.request(
            "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST",
            {"status": "offline", "source": "different-request"}, headers
        )
        self.assertEqual(first[0], 200)
        self.assertEqual(second[0], 409)
        self.assertEqual(second[1]["error"], "idempotency_key_reused")

    def test_idempotency_registry_retention_is_bounded(self):
        from unittest.mock import patch
        with patch.object(server, "MAX_IDEMPOTENCY_ROWS", 2):
            for index in range(3):
                code, _ = self.request(
                    "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST",
                    {"status": "online", "source": "bounded-key-%d" % index},
                    {"Idempotency-Key": "bounded-request-key-%04d" % index}
                )
                self.assertEqual(code, 200)
        with server.connect() as db:
            count = db.execute("SELECT COUNT(*) FROM admin_requests").fetchone()[0]
            oldest = db.execute(
                "SELECT idempotency_key FROM admin_requests ORDER BY created_at ASC, rowid ASC LIMIT 1"
            ).fetchone()[0]
        self.assertEqual(count, 2)
        self.assertEqual(oldest, "bounded-request-key-0001")

    def test_admin_rejects_malformed_idempotency_key(self):
        code, payload = self.request(
            "/v1/core/domains/01/status", server.ADMIN_TOKEN, "POST",
            {"status": "online", "source": "test"},
            {"Idempotency-Key": "bad"}
        )
        self.assertEqual(code, 400)
        self.assertEqual(payload["error"], "invalid_idempotency_key")

    def test_unsupported_http_methods_are_rejected_without_mutation(self):
        connection = http.client.HTTPConnection(
            "127.0.0.1", self.httpd.server_address[1], timeout=3
        )
        try:
            connection.request("PUT", "/v1/core/domains/01/status")
            response = connection.getresponse()
            response.read()
            self.assertEqual(response.status, 405)
            self.assertEqual(response.getheader("Allow"), "GET, POST")
            self.assertEqual(response.getheader("Cache-Control"), "no-store")
            self.assertEqual(response.getheader("Content-Length"), "0")
        finally:
            connection.close()
        with server.connect() as db:
            status = db.execute("SELECT status FROM domains WHERE id='01'").fetchone()[0]
            count = db.execute("SELECT COUNT(*) FROM events").fetchone()[0]
        self.assertEqual(status, "pending")
        self.assertEqual(count, 0)


    def test_admin_rejects_transfer_encoding_request_framing(self):
        connection = http.client.HTTPConnection("127.0.0.1", self.httpd.server_address[1], timeout=3)
        try:
            connection.putrequest("POST", "/v1/core/domains/01/status")
            connection.putheader("Authorization", "Bearer " + server.ADMIN_TOKEN)
            connection.putheader("Content-Type", "application/json")
            connection.putheader("Transfer-Encoding", "chunked")
            connection.endheaders()
            response = connection.getresponse()
            payload = json.loads(response.read().decode("utf-8"))
            self.assertEqual(response.status, 400)
            self.assertEqual(payload["error"], "transfer_encoding_not_supported")
        finally:
            connection.close()
        with server.connect() as db:
            self.assertEqual(db.execute("SELECT COUNT(*) FROM events").fetchone()[0], 0)

    def test_admin_rejects_duplicate_content_length_headers(self):
        connection = http.client.HTTPConnection("127.0.0.1", self.httpd.server_address[1], timeout=3)
        try:
            connection.putrequest("POST", "/v1/core/domains/01/status")
            connection.putheader("Authorization", "Bearer " + server.ADMIN_TOKEN)
            connection.putheader("Content-Type", "application/json")
            connection.putheader("Content-Length", "2")
            connection.putheader("Content-Length", "2")
            connection.endheaders()
            response = connection.getresponse()
            payload = json.loads(response.read().decode("utf-8"))
            self.assertEqual(response.status, 400)
            self.assertEqual(payload["error"], "duplicate_content_length")
        finally:
            connection.close()
        with server.connect() as db:
            self.assertEqual(db.execute("SELECT COUNT(*) FROM events").fetchone()[0], 0)

    def test_admin_rejects_duplicate_authorization_headers(self):
        connection = http.client.HTTPConnection("127.0.0.1", self.httpd.server_address[1], timeout=3)
        try:
            connection.putrequest("GET", "/v1/core/events")
            connection.putheader("Authorization", "Bearer " + server.ADMIN_TOKEN)
            connection.putheader("Authorization", "Bearer " + server.READ_TOKEN)
            connection.endheaders()
            response = connection.getresponse()
            payload = json.loads(response.read().decode("utf-8"))
            self.assertEqual(response.status, 401)
            self.assertEqual(payload["error"], "unauthorized")
        finally:
            connection.close()

    def test_unknown_route_is_not_found(self):
        code, _ = self.request("/not-a-route")
        self.assertEqual(code, 404)

    def test_pegasus_chat_requires_dedicated_founder_token(self):
        from unittest.mock import patch

        class Authenticator:
            def authenticate(self, token):
                return token == "founder-" + ("f" * 40)

        class Endpoint:
            max_body_bytes = 16384
            def handle(self, founder_id, content_type, body):
                raise AssertionError("unauthorized request must not reach endpoint")

        with patch.object(server, "PEGASUS_AUTHENTICATOR", Authenticator()), patch.object(
            server, "PEGASUS_ENDPOINT", Endpoint()
        ):
            code, payload = self.request(
                "/v1/pegasus/chat", server.READ_TOKEN, "POST", {"message": "status"}
            )
        self.assertEqual(code, 401)
        self.assertEqual(payload["error"], "unauthorized")

    def test_pegasus_chat_delegates_only_after_founder_authentication(self):
        from unittest.mock import patch

        class Authenticator:
            def authenticate(self, token):
                return token == "founder-" + ("f" * 40)

        class Endpoint:
            max_body_bytes = 16384
            def __init__(self):
                self.calls = []
            def handle(self, founder_id, content_type, body):
                self.calls.append((founder_id, content_type, body))
                return 200, {"answer": "Respuesta de prueba"}

        endpoint = Endpoint()
        token = "founder-" + ("f" * 40)
        with patch.object(server, "PEGASUS_AUTHENTICATOR", Authenticator()), patch.object(
            server, "PEGASUS_ENDPOINT", endpoint
        ):
            code, payload = self.request(
                "/v1/pegasus/chat", token, "POST", {"message": "Revisa PEGADOS"}
            )
        self.assertEqual(code, 200)
        self.assertEqual(payload["answer"], "Respuesta de prueba")
        self.assertEqual(len(endpoint.calls), 1)
        self.assertEqual(endpoint.calls[0][0], "PEGADOS_OWNER")
        self.assertEqual(endpoint.calls[0][1], "application/json")
        self.assertEqual(json.loads(endpoint.calls[0][2].decode("utf-8")), {"message": "Revisa PEGADOS"})

if __name__ == "__main__":
    unittest.main()
