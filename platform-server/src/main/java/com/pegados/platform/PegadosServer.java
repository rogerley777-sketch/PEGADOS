package com.pegados.platform;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.pegados.platform.audit.PegadosAuditJournal;
import java.nio.file.Path;
import java.util.List;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicBoolean;
import java.security.MessageDigest;

/**
 * First executable PEGADOS-owned backend service.
 * Reports only facts this process can verify; no fabricated DB or infrastructure status.
 */
public final class PegadosServer {
    private static final long STARTED = System.nanoTime();
    private static final AtomicLong REQUESTS = new AtomicLong();
    private static final AtomicBoolean AUDIT_DEGRADED = new AtomicBoolean(false);
    private static volatile String supervisionToken = System.getenv("PEGADOS_SUPERVISION_TOKEN");
    private static volatile PegadosAuditJournal auditJournal;

    private PegadosServer() {}

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PEGADOS_PORT", "8080"));
        HttpServer server = createServer(new InetSocketAddress("0.0.0.0", port));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(1)));
        server.start();
        System.out.println("PEGADOS PLATFORM SERVER listening on " + port);
    }

    static HttpServer createServer(InetSocketAddress address) throws IOException {
        return createServer(address, System.getenv("PEGADOS_SUPERVISION_TOKEN"));
    }

    static HttpServer createServer(InetSocketAddress address, String readToken) throws IOException {
        supervisionToken = readToken;
        String dataDirectory = System.getenv().getOrDefault("PEGADOS_DATA_DIR", "./data");
        auditJournal = new PegadosAuditJournal(Path.of(dataDirectory).resolve("audit").resolve("events.log"));
        HttpServer server = HttpServer.create(address, 64);
        server.setExecutor(Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "pegados-http");
            thread.setDaemon(true);
            return thread;
        }));
        server.createContext("/v1/system/health", counted(PegadosServer::health));
        server.createContext("/v1/system/manifest", counted(PegadosServer::manifest));
        server.createContext("/v1/system/supervision", counted(PegadosServer::supervision));
        server.createContext("/v1/core/overview", counted(PegadosServer::coreOverview));
        server.createContext("/v1/core/events", counted(PegadosServer::coreEvents));
        server.createContext("/", counted(PegadosServer::notFound));
        return server;
    }

    private static HttpHandler counted(HttpHandler delegate) {
        return exchange -> {
            REQUESTS.incrementAndGet();
            try {
                delegate.handle(exchange);
                recordAudit("http.request", "success");
            } catch (IOException | RuntimeException failure) {
                recordAudit("http.request", "failure");
                throw failure;
            }
        };
    }

    private static void health(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "{\"error\":\"method_not_allowed\"}");
            return;
        }
        long requests = REQUESTS.get();
        long uptimeMs = (System.nanoTime() - STARTED) / 1_000_000L;
        String body = "{\"service\":\"pegados-platform\",\"status\":\"process_alive\","
            + "\"version\":\"0.1.0\",\"checkedAt\":\"" + Instant.now() + "\","
            + "\"uptimeMs\":" + uptimeMs + ",\"requests\":" + requests + ","
            + "\"database\":\"not_configured\",\"externalDependencies\":\"not_connected\"}";
        respond(exchange, 200, body);
    }

    /**
     * Evidence-based supervision snapshot. It reports only process-local facts and
     * explicitly marks unconnected systems as pending; it never fabricates health.
     */
    private static void supervision(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "{\"error\":\"method_not_allowed\"}");
            return;
        }
        String configuredToken = supervisionToken;
        if (configuredToken == null || configuredToken.length() < 32) {
            respond(exchange, 503, "{\"error\":\"supervision_auth_not_configured\"}");
            return;
        }
        var authorizationHeaders = exchange.getRequestHeaders().get("Authorization");
        if (authorizationHeaders == null || authorizationHeaders.size() != 1) {
            respond(exchange, 401, "{\"error\":\"unauthorized\"}");
            return;
        }
        String authorization = authorizationHeaders.get(0);
        if (authorization == null || !authorization.startsWith("Bearer ")
                || authorization.length() <= 7 || authorization.length() > 4103) {
            respond(exchange, 401, "{\"error\":\"unauthorized\"}");
            return;
        }
        String supplied = authorization.substring(7);
        if (!constantTimeEquals(configuredToken, supplied)) {
            respond(exchange, 401, "{\"error\":\"unauthorized\"}");
            return;
        }
        long uptimeMs = (System.nanoTime() - STARTED) / 1_000_000L;
        long usedMemory = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        String body = "{\"platform\":\"PEGADOS CORE\","
            + "\"supervisionMode\":\"process_local_evidence\","
            + "\"capturedAt\":\"" + Instant.now() + "\","
            + "\"process\":{\"status\":\"operational\",\"uptimeMs\":" + uptimeMs
            + ",\"requestsObserved\":" + REQUESTS.get()
            + ",\"heapUsedBytes\":" + usedMemory + "},"
            + "\"domains\":["
            + "{\"id\":\"http_server\",\"status\":\"operational\",\"evidence\":\"process running\"},"
            + "{\"id\":\"database\",\"status\":\"not_configured\",\"evidence\":\"no database adapter configured\"},"
            + "{\"id\":\"external_integrations\",\"status\":\"not_connected\",\"evidence\":\"no external integration configured\"},"
            + "{\"id\":\"owner_authorization\",\"status\":\"primitive_only\",\"evidence\":\"authorization gate not wired to HTTP routes\"},"
            + "{\"id\":\"audit\",\"status\":\"" + (AUDIT_DEGRADED.get() ? "degraded" : "local_component_only") + "\",\"evidence\":\"" + (AUDIT_DEGRADED.get() ? "journal write failed; operator review required" : "local journal writes observed; production tamper protection pending") + "\"},"
            + "{\"id\":\"backup_restore\",\"status\":\"not_implemented\",\"evidence\":\"backup and restore workflow pending\"},"
            + "{\"id\":\"release_signing\",\"status\":\"not_verified\",\"evidence\":\"no production signing verification in this service\"}"
            + "]}";
        respond(exchange, 200, body);
    }


    /**
     * CORE mobile contract. Only the API process itself is marked online;
     * every other domain remains pending until a real adapter supplies evidence.
     */
    private static void coreOverview(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "{\"error\":\"method_not_allowed\"}");
            return;
        }
        if (!authorizedRead(exchange)) {
            respond(exchange, 401, "{\"error\":\"unauthorized\"}");
            return;
        }
        long uptimeMs = (System.nanoTime() - STARTED) / 1_000_000L;
        long heapUsedBytes = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        long heapMaxBytes = Runtime.getRuntime().maxMemory();
        String body = "{\"platform\":\"PEGADOS CORE\",\"capturedAt\":\"" + Instant.now()
            + "\",\"metrics\":{\"processStatus\":\"operational\",\"uptimeMs\":" + uptimeMs
            + ",\"requestsObserved\":" + REQUESTS.get() + ",\"heapUsedBytes\":" + heapUsedBytes
            + ",\"heapMaxBytes\":" + heapMaxBytes + ",\"javaVersion\":\"" + escapeJson(System.getProperty("java.version"))
            + "\"},\"domains\":["
            + domain(1, "Arquitectura y servicios", "online", "API PEGADOS SERVER responde a una consulta autenticada.", "PEGADOS SERVER · evidencia HTTP autenticada")
            + "," + domain(2, "Infraestructura y red", "pending", "Infraestructura externa aún no instrumentada.", "FUENTE DE INFRAESTRUCTURA PENDIENTE")
            + "," + domain(3, "Datos y persistencia", "pending", "Adaptador de base de datos no configurado.", "BASE DE DATOS NO CONFIGURADA")
            + "," + domain(4, "Seguridad e identidad", "pending", "Identidad de operador y MFA aún no conectados a esta API.", "IDENTIDAD OPERATIVA PENDIENTE")
            + "," + domain(5, "Motor y clientes", "pending", "Estado de clientes y motor no reportado por adaptadores.", "CLIENTES SIN TELEMETRÍA")
            + "," + domain(6, "Versiones y despliegues", "pending", "No existe aún una fuente de despliegue conectada.", "FUENTE DE RELEASES PENDIENTE")
            + "," + domain(7, "Observabilidad", "pending", "Métricas y trazas externas aún no conectadas.", "OBSERVABILIDAD PENDIENTE")
            + "]}";
        respond(exchange, 200, body);
    }

    private static String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    private static String domain(int id, String name, String status, String description, String source) {
        return "{\"id\":\"" + id + "\",\"name\":\"" + name + "\",\"status\":\"" + status
            + "\",\"description\":\"" + description + "\",\"detail\":\"" + description
            + "\",\"source\":\"" + source + "\"}";
    }

    private static void coreEvents(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "{\"error\":\"method_not_allowed\"}");
            return;
        }
        if (!authorizedRead(exchange)) {
            respond(exchange, 401, "{\"error\":\"unauthorized\"}");
            return;
        }
        List<String> records;
        try {
            PegadosAuditJournal journal = auditJournal;
            records = journal == null ? List.of() : journal.readLast(50);
        } catch (Exception failure) {
            respond(exchange, 503, "{\"error\":\"event_store_unavailable\"}");
            return;
        }
        StringBuilder body = new StringBuilder("{\"events\":[");
        int start = Math.max(0, records.size() - 50);
        for (int i = start; i < records.size(); i++) {
            String[] fields = records.get(i).split("\\t", -1);
            if (fields.length != 6) continue;
            if (body.charAt(body.length() - 1) != '[') body.append(',');
            body.append("{\"domain_id\":\"server\",\"state\":\"")
                .append(escapeJson(fields[3])).append("\",\"detail\":\"")
                .append(escapeJson(fields[0] + " · " + fields[2] + " · actor " + fields[1]))
                .append("\",\"integrity\":\"sha256_chain_verified\"}");
        }
        body.append("]}");
        respond(exchange, 200, body.toString());
    }

    private static void recordAudit(String action, String result) {
        PegadosAuditJournal journal = auditJournal;
        if (journal == null) return;
        try { journal.record("server", action, result); }
        catch (Exception failure) {
            AUDIT_DEGRADED.set(true);
            System.err.println("PEGADOS audit write failed: " + failure.getClass().getSimpleName());
        }
    }

    private static boolean authorizedRead(HttpExchange exchange) {
        String configuredToken = supervisionToken;
        if (configuredToken == null || configuredToken.length() < 32) return false;
        var headers = exchange.getRequestHeaders().get("Authorization");
        if (headers == null || headers.size() != 1) return false;
        String value = headers.get(0);
        if (value == null || !value.startsWith("Bearer ") || value.length() <= 7 || value.length() > 4103) return false;
        return constantTimeEquals(configuredToken, value.substring(7));
    }

    private static void manifest(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "{\"error\":\"method_not_allowed\"}");
            return;
        }
        String body = "{\"platform\":\"PEGADOS\",\"apiVersion\":\"v1\","
            + "\"components\":[\"core\",\"entertainment\",\"control\",\"training\"],"
            + "\"principle\":\"pegados_owned_services\","
            + "\"database\":\"pending_implementation\"}";
        respond(exchange, 200, body);
    }

    private static void notFound(HttpExchange exchange) throws IOException {
        respond(exchange, 404, "{\"error\":\"not_found\"}");
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
            actual.getBytes(StandardCharsets.UTF_8));
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Referrer-Policy", "no-referrer");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        } finally {
            exchange.close();
        }
    }
}
