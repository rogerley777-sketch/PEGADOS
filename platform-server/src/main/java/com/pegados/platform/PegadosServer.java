package com.pegados.platform;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.security.MessageDigest;

/**
 * First executable PEGADOS-owned backend service.
 * Reports only facts this process can verify; no fabricated DB or infrastructure status.
 */
public final class PegadosServer {
    private static final long STARTED = System.nanoTime();
    private static final AtomicLong REQUESTS = new AtomicLong();
    private static volatile String supervisionToken = System.getenv("PEGADOS_SUPERVISION_TOKEN");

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
        HttpServer server = HttpServer.create(address, 64);
        server.setExecutor(Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "pegados-http");
            thread.setDaemon(true);
            return thread;
        }));
        server.createContext("/v1/system/health", PegadosServer::health);
        server.createContext("/v1/system/manifest", PegadosServer::manifest);
        server.createContext("/v1/system/supervision", PegadosServer::supervision);
        server.createContext("/", PegadosServer::notFound);
        return server;
    }

    private static void health(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "{\"error\":\"method_not_allowed\"}");
            return;
        }
        long requests = REQUESTS.incrementAndGet();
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
            + "{\"id\":\"audit\",\"status\":\"local_component_only\",\"evidence\":\"local journal component exists; production tamper protection pending\"},"
            + "{\"id\":\"backup_restore\",\"status\":\"not_implemented\",\"evidence\":\"backup and restore workflow pending\"},"
            + "{\"id\":\"release_signing\",\"status\":\"not_verified\",\"evidence\":\"no production signing verification in this service\"}"
            + "]}";
        respond(exchange, 200, body);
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
