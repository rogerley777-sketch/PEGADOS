#!/usr/bin/env python3
"""PEGADOS CORE private control API. Python standard library only."""
import hmac
import hashlib
import json
import os
import re
import sqlite3
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import threading
from pathlib import Path
from urllib.parse import urlparse, parse_qs
import shutil
import time
import resource
import sys

ASSISTANT_DIR = ROOT.parent / "assistant"
sys.path.insert(0, str(ASSISTANT_DIR))
PEGASUS_ENDPOINT = None
PEGASUS_AUTHENTICATOR = None

ROOT = Path(__file__).resolve().parent
DB_PATH = Path(os.environ.get("PEGADOS_CORE_DB", str(ROOT / "data" / "core.db")))
READ_TOKEN = os.environ.get("PEGADOS_CORE_READ_TOKEN", "")
ADMIN_TOKEN = os.environ.get("PEGADOS_CONTROL_ADMIN_TOKEN", "")
BIND = os.environ.get("PEGADOS_CORE_BIND", "127.0.0.1")
PORT = int(os.environ.get("PEGADOS_CORE_PORT", "8787"))
DOMAINS = [
    ("01", "Arquitectura y servicios", "Módulos, dependencias, contratos, servicios y APIs internas."),
    ("02", "Infraestructura y red", "Servidores, disponibilidad, latencia, almacenamiento y respaldos."),
    ("03", "Datos y persistencia", "Bases de datos, integridad, migraciones y continuidad de datos."),
    ("04", "Seguridad e identidad", "Autenticación, permisos, sesiones, auditoría y protección de secretos."),
    ("05", "Motor y clientes", "Reproductor, aplicaciones Android, web, TV e integraciones."),
    ("06", "Versiones y despliegues", "Compilaciones, releases, compatibilidad, cambios y reversión."),
    ("07", "Observabilidad", "Métricas, registros, trazas, alertas e incidentes tecnológicos."),
]
VALID_STATES = {"pending", "online", "degraded", "offline"}
MAX_EVENT_ROWS = 10000
MAX_IDEMPOTENCY_ROWS = 10000
REQUEST_SOCKET_TIMEOUT_SECONDS = 15
PROCESS_STARTED_MONOTONIC = time.monotonic()
REQUEST_COUNT = 0
REQUEST_COUNT_LOCK = threading.Lock()


def process_memory_metrics():
    """Return real Linux RSS and peak RSS in bytes; zero only when unavailable."""
    current_rss = 0
    try:
        with open("/proc/self/statm", "r", encoding="ascii") as statm:
            resident_pages = int(statm.read().split()[1])
        current_rss = resident_pages * os.sysconf("SC_PAGE_SIZE")
    except (OSError, ValueError, IndexError):
        pass
    peak_rss = 0
    try:
        # Linux reports ru_maxrss in KiB.
        peak_rss = int(resource.getrusage(resource.RUSAGE_SELF).ru_maxrss) * 1024
    except (AttributeError, OSError, ValueError):
        pass
    return current_rss, peak_rss


def runtime_metrics():
    with REQUEST_COUNT_LOCK:
        observed = REQUEST_COUNT
    rss, peak_rss = process_memory_metrics()
    return {
        "uptimeMs": max(0, int((time.monotonic() - PROCESS_STARTED_MONOTONIC) * 1000)),
        "requestsObserved": observed,
        "processRssBytes": rss,
        "processPeakRssBytes": peak_rss,
    }

def reject_duplicate_json_keys(pairs):
    """Reject ambiguous JSON objects instead of silently accepting the last value."""
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError("duplicate_json_key")
        result[key] = value
    return result


def connect():
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(DB_PATH, timeout=10)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA busy_timeout=10000")
    return conn

def initialize():
    if len(READ_TOKEN) < 40 or len(ADMIN_TOKEN) < 40 or hmac.compare_digest(READ_TOKEN, ADMIN_TOKEN):
        raise SystemExit("Set two different random secrets: PEGADOS_CORE_READ_TOKEN and PEGADOS_CONTROL_ADMIN_TOKEN (40+ characters each).")
    with connect() as db:
        # WAL improves local read/write coexistence for the single-host pilot.
        # Keep this database on local persistent storage, never a shared network filesystem.
        db.execute("PRAGMA journal_mode=WAL")
        db.execute("PRAGMA synchronous=FULL")
        db.execute("""CREATE TABLE IF NOT EXISTS domains (
            id TEXT PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL,
            status TEXT NOT NULL DEFAULT 'pending', source TEXT NOT NULL DEFAULT 'not-configured',
            detail TEXT NOT NULL DEFAULT 'Fuente propia pendiente de conectar', checked_at TEXT
        )""")
        db.execute("""CREATE TABLE IF NOT EXISTS events (
            id INTEGER PRIMARY KEY AUTOINCREMENT, domain_id TEXT NOT NULL,
            state TEXT NOT NULL, source TEXT NOT NULL, detail TEXT NOT NULL,
            created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ','now'))
        )""")
        # Additive migration: preserve existing event history on pilot databases.
        event_columns = {row["name"] for row in db.execute("PRAGMA table_info(events)")}
        if "previous_state" not in event_columns:
            db.execute("ALTER TABLE events ADD COLUMN previous_state TEXT")
        if "actor_type" not in event_columns:
            db.execute("ALTER TABLE events ADD COLUMN actor_type TEXT")
        db.execute("""CREATE TABLE IF NOT EXISTS admin_requests (
            idempotency_key TEXT PRIMARY KEY,
            payload_hash TEXT NOT NULL,
            response_json TEXT NOT NULL,
            created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ','now'))
        )""")
        db.execute("CREATE INDEX IF NOT EXISTS idx_events_id_desc ON events(id DESC)")
        for item in DOMAINS:
            db.execute("INSERT OR IGNORE INTO domains(id,name,description) VALUES(?,?,?)", item)
        db.commit()
    try:
        os.chmod(DB_PATH, 0o600)
    except OSError:
        pass

def refresh_core_checks(db):
    """Refresh only checks the CORE host can prove locally; leave other domains pending."""
    disk = shutil.disk_usage(DB_PATH.parent)
    free_gb = disk.free / (1024 ** 3)
    db.execute(
        "UPDATE domains SET status='degraded',source=?,detail=?,checked_at=strftime('%Y-%m-%dT%H:%M:%fZ','now') WHERE id='02'",
        ("PEGADOS CORE host", "Almacenamiento local verificado: %.2f GB libres. Red externa, nodos adicionales y backups remotos aún no instrumentados." % free_gb)
    )

    integrity = db.execute("PRAGMA integrity_check").fetchone()[0]
    db_state = "online" if integrity == "ok" else "degraded"
    db.execute(
        "UPDATE domains SET status=?,source=?,detail=?,checked_at=strftime('%Y-%m-%dT%H:%M:%fZ','now') WHERE id='03'",
        (db_state, "SQLite integrity_check", "Integridad de la base local: " + str(integrity))
    )

    auth_ok = len(READ_TOKEN) >= 40 and len(ADMIN_TOKEN) >= 40 and not hmac.compare_digest(READ_TOKEN, ADMIN_TOKEN)
    auth_state = "online" if auth_ok else "degraded"
    db.execute(
        "UPDATE domains SET status=?,source=?,detail=?,checked_at=strftime('%Y-%m-%dT%H:%M:%fZ','now') WHERE id='04'",
        (auth_state, "PEGADOS CORE authentication", "Credenciales CORE de solo lectura y CONTROL administrativo separadas." if auth_ok else "Separación de credenciales no verificada.")
    )

    event_count = db.execute("SELECT COUNT(*) FROM events").fetchone()[0]
    db.execute(
        "UPDATE domains SET status='online',source=?,detail=?,checked_at=strftime('%Y-%m-%dT%H:%M:%fZ','now') WHERE id='07'",
        ("PEGADOS CORE event store", "Registro persistente de eventos disponible; %d eventos almacenados." % event_count)
    )

class BoundedThreadingHTTPServer(ThreadingHTTPServer):
    """Bound per-process request threads; scale out behind a load balancer."""
    request_queue_size = 128

    def __init__(self, server_address, RequestHandlerClass, max_concurrent_requests=64):
        if not 1 <= int(max_concurrent_requests) <= 512:
            raise ValueError("max_concurrent_requests must be between 1 and 512")
        self.max_concurrent_requests = int(max_concurrent_requests)
        self._request_slots = threading.BoundedSemaphore(self.max_concurrent_requests)
        super().__init__(server_address, RequestHandlerClass)

    def get_request(self):
        request, client_address = super().get_request()
        request.settimeout(REQUEST_SOCKET_TIMEOUT_SECONDS)
        return request, client_address

    def process_request(self, request, client_address):
        if not self._request_slots.acquire(blocking=False):
            try:
                request.sendall(
                    b"HTTP/1.1 503 Service Unavailable\r\n"
                    b"Connection: close\r\n"
                    b"Content-Length: 0\r\n"
                    b"Retry-After: 1\r\n\r\n"
                )
            except OSError:
                pass
            finally:
                self.shutdown_request(request)
            return
        try:
            super().process_request(request, client_address)
        except Exception:
            self._request_slots.release()
            raise

    def process_request_thread(self, request, client_address):
        try:
            super().process_request_thread(request, client_address)
        finally:
            self._request_slots.release()


class Handler(BaseHTTPRequestHandler):
    server_version = "PEGADOS-CORE"
    sys_version = ""

    def handle_one_request(self):
        global REQUEST_COUNT
        with REQUEST_COUNT_LOCK:
            REQUEST_COUNT += 1
        return super().handle_one_request()

    def log_message(self, fmt, *args):
        # Never log request headers or authorization tokens.
        return

    def send_json(self, code, payload):
        body = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Referrer-Policy", "no-referrer")
        self.end_headers()
        self.wfile.write(body)

    def authorized(self, admin_only=False):
        authorization_values = self.headers.get_all("Authorization", [])
        if len(authorization_values) != 1:
            return False
        supplied = authorization_values[0].encode()
        read_expected = ("Bearer " + READ_TOKEN).encode()
        admin_expected = ("Bearer " + ADMIN_TOKEN).encode()
        is_admin = hmac.compare_digest(supplied, admin_expected)
        is_reader = hmac.compare_digest(supplied, read_expected)
        return is_admin or (is_reader and not admin_only)

    def method_not_allowed(self):
        self.send_response(405)
        self.send_header("Allow", "GET, POST")
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Referrer-Policy", "no-referrer")
        self.send_header("Content-Length", "0")
        self.end_headers()

    def do_HEAD(self):
        return self.method_not_allowed()

    def do_PUT(self):
        return self.method_not_allowed()

    def do_PATCH(self):
        return self.method_not_allowed()

    def do_DELETE(self):
        return self.method_not_allowed()

    def do_OPTIONS(self):
        return self.method_not_allowed()

    def do_GET(self):
        path = urlparse(self.path).path
        if path == "/health":
            try:
                # Public probe for the reverse proxy only: disclose no internal
                # product name, storage details, or domain inventory.
                with connect() as db:
                    db.execute("SELECT 1").fetchone()
                return self.send_json(200, {"status": "healthy"})
            except sqlite3.Error:
                # Keep the public probe intentionally non-descriptive.
                return self.send_json(503, {"status": "unhealthy"})
        if path not in ("/v1/core/overview", "/v1/core/events"):
            return self.send_json(404, {"error": "not_found"})
        if not self.authorized():
            return self.send_json(401, {"error": "unauthorized"})
        with connect() as db:
            if path == "/v1/core/events":
                query = parse_qs(urlparse(self.path).query)
                try:
                    limit = min(100, max(1, int(query.get("limit", ["50"])[0])))
                except ValueError:
                    return self.send_json(400, {"error": "invalid_limit"})
                events = db.execute(
                    "SELECT id,domain_id,previous_state,state,actor_type,source,detail,created_at FROM events ORDER BY id DESC LIMIT ?",
                    (limit,)
                ).fetchall()
                return self.send_json(200, {"events": [dict(row) for row in events]})
            refresh_core_checks(db)
            db.commit()
            rows = db.execute("SELECT id,name,description,status,source,detail,checked_at FROM domains ORDER BY id").fetchall()
        domains = [dict(row) for row in rows]
        counts = {state: sum(1 for item in domains if item["status"] == state) for state in VALID_STATES}
        return self.send_json(200, {
            "system": "PEGADOS CORE", "mode": "read-only-overview",
            "domains": domains, "summary": counts, "metrics": runtime_metrics()
        })

    def do_POST(self):
        path = urlparse(self.path).path
        if path == "/v1/pegasus/chat":
            if PEGASUS_ENDPOINT is None or PEGASUS_AUTHENTICATOR is None:
                return self.send_json(503, {"error": "pegasus_not_configured"})
            values = self.headers.get_all("Authorization", [])
            if len(values) != 1 or not values[0].startswith("Bearer "):
                return self.send_json(401, {"error": "unauthorized"})
            supplied = values[0][7:]
            if not PEGASUS_AUTHENTICATOR.authenticate(supplied):
                return self.send_json(401, {"error": "unauthorized"})
            content_type = self.headers.get("Content-Type", "")
            if self.headers.get_all("Transfer-Encoding", []):
                self.close_connection = True
                return self.send_json(400, {"error": "transfer_encoding_not_supported"})
            lengths = self.headers.get_all("Content-Length", [])
            if len(lengths) != 1 or not lengths[0].isdigit():
                self.close_connection = True
                return self.send_json(400, {"error": "content_length_required"})
            length = int(lengths[0])
            if length > PEGASUS_ENDPOINT.max_body_bytes:
                self.close_connection = True
                return self.send_json(413, {"error": "body_too_large"})
            if length < 1:
                return self.send_json(400, {"error": "empty_body"})
            body = self.rfile.read(length)
            status, payload = PEGASUS_ENDPOINT.handle(
                founder_id="PEGADOS_OWNER", content_type=content_type, body=body
            )
            return self.send_json(status, payload)
        match = re.fullmatch(r"/v1/core/domains/(0[1-7])/status", path)
        if not match:
            return self.send_json(404, {"error": "not_found"})
        if not self.authorized(admin_only=True):
            return self.send_json(401, {"error": "unauthorized"})
        try:
            content_type = self.headers.get("Content-Type", "").split(";", 1)[0].strip().lower()
            if content_type != "application/json":
                return self.send_json(415, {"error": "application_json_required"})
            # Reject ambiguous framing before reading any request body.
            if self.headers.get_all("Transfer-Encoding", []):
                self.close_connection = True
                return self.send_json(400, {"error": "transfer_encoding_not_supported"})
            content_lengths = self.headers.get_all("Content-Length", [])
            if len(content_lengths) > 1:
                self.close_connection = True
                return self.send_json(400, {"error": "duplicate_content_length"})
            raw_length = content_lengths[0] if content_lengths else None
            if raw_length is None:
                return self.send_json(411, {"error": "content_length_required"})
            if not raw_length.isdigit():
                return self.send_json(400, {"error": "invalid_content_length"})
            length = int(raw_length)
            if length < 2:
                return self.send_json(400, {"error": "empty_body"})
            if length > 4096:
                self.close_connection = True
                return self.send_json(413, {"error": "body_too_large"})
            payload = json.loads(self.rfile.read(length).decode("utf-8"), object_pairs_hook=reject_duplicate_json_keys)
            if not isinstance(payload, dict):
                return self.send_json(400, {"error": "json_object_required"})
            if set(payload) - {"status", "source", "detail"}:
                return self.send_json(400, {"error": "unexpected_json_field"})
            state = payload.get("status")
            source_value = payload.get("source")
            detail_value = payload.get("detail", "")
            # Reject non-string metadata instead of coercing arbitrary JSON values.
            if (
                not isinstance(state, str)
                or state not in VALID_STATES
                or not isinstance(source_value, str)
                or not source_value.strip()
                or len(source_value) > 80
                or not isinstance(detail_value, str)
                or len(detail_value) > 500
            ):
                return self.send_json(400, {"error": "invalid_status_or_metadata"})
            source = source_value.strip()
            detail = detail_value.strip()
            domain_id = match.group(1)
            idempotency_key = self.headers.get("Idempotency-Key", "").strip()
            if idempotency_key and not re.fullmatch(r"[A-Za-z0-9._:-]{16,128}", idempotency_key):
                return self.send_json(400, {"error": "invalid_idempotency_key"})
            response_payload = {"updated": True, "domain": domain_id, "status": state}
            canonical_payload = json.dumps(
                {"domain": domain_id, "status": state, "source": source, "detail": detail},
                sort_keys=True, separators=(",", ":"), ensure_ascii=False
            ).encode("utf-8")
            payload_hash = hashlib.sha256(canonical_payload).hexdigest()
            with connect() as db:
                # Serialize writes so concurrent retries cannot duplicate an audit event.
                db.execute("BEGIN IMMEDIATE")
                if idempotency_key:
                    previous = db.execute(
                        "SELECT payload_hash,response_json FROM admin_requests WHERE idempotency_key=?",
                        (idempotency_key,)
                    ).fetchone()
                    if previous:
                        if not hmac.compare_digest(previous["payload_hash"], payload_hash):
                            db.rollback()
                            return self.send_json(409, {"error": "idempotency_key_reused"})
                        db.commit()
                        return self.send_json(200, json.loads(previous["response_json"]))
                current = db.execute("SELECT status FROM domains WHERE id=?", (domain_id,)).fetchone()
                if not current:
                    db.rollback()
                    return self.send_json(404, {"error": "unknown_domain"})
                previous_state = current["status"]
                db.execute("UPDATE domains SET status=?,source=?,detail=?,checked_at=strftime('%Y-%m-%dT%H:%M:%fZ','now') WHERE id=?",
                           (state, source, detail, domain_id))
                # The shared credential identifies CONTROL, not a human operator.
                db.execute(
                    "INSERT INTO events(domain_id,previous_state,state,actor_type,source,detail) VALUES(?,?,?,?,?,?)",
                    (domain_id, previous_state, state, "control-admin-credential", source, detail)
                )
                db.execute(
                    "DELETE FROM events WHERE id NOT IN (SELECT id FROM events ORDER BY id DESC LIMIT ?)",
                    (MAX_EVENT_ROWS,)
                )
                if idempotency_key:
                    db.execute(
                        "INSERT INTO admin_requests(idempotency_key,payload_hash,response_json) VALUES(?,?,?)",
                        (idempotency_key, payload_hash, json.dumps(response_payload, separators=(",", ":")))
                    )
                    # Keep the single-host pilot's retry registry bounded. Keys
                    # evicted by this cap are outside the guaranteed retry window.
                    db.execute(
                        "DELETE FROM admin_requests WHERE idempotency_key NOT IN "
                        "(SELECT idempotency_key FROM admin_requests ORDER BY created_at DESC, rowid DESC LIMIT ?)",
                        (MAX_IDEMPOTENCY_ROWS,)
                    )
                db.commit()
            return self.send_json(200, response_payload)
        except (ValueError, UnicodeDecodeError, json.JSONDecodeError):
            return self.send_json(400, {"error": "invalid_json"})

def main():
    global PEGASUS_ENDPOINT, PEGASUS_AUTHENTICATOR
    initialize()
    if os.environ.get("PEGADOS_PEGASUS_FOUNDER_TOKEN"):
        try:
            from private_service import build_private_pegasus_endpoint
            PEGASUS_ENDPOINT, PEGASUS_AUTHENTICATOR = build_private_pegasus_endpoint()
        except Exception as exc:
            # Do not leak provider configuration, credentials, or exception text.
            print("PEGASUS IA disabled: private service configuration invalid (%s)." % type(exc).__name__, flush=True)
    max_requests = int(os.environ.get("PEGADOS_CORE_MAX_CONCURRENT_REQUESTS", "64"))
    httpd = BoundedThreadingHTTPServer((BIND, PORT), Handler, max_requests)
    httpd.daemon_threads = True
    print("PEGADOS CORE private API listening on %s:%s" % (BIND, PORT), flush=True)
    httpd.serve_forever()

if __name__ == "__main__":
    main()
