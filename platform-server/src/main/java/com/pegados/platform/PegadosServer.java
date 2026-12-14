package com.pegados.platform;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * First executable PEGADOS-owned backend service.
 * Reports only facts this process can verify; no fabricated DB or infrastructure status.
 */
public final class PegadosServer {
    private static final long STARTED = System.nanoTime();
    private static final AtomicLong REQUESTS = new AtomicLong();

    private PegadosServer() {}

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PEGADOS_PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 64);
        server.setExecutor(Executors.newFixedThreadPool(
            Math.max(4, Runtime.getRuntime().availableProcessors())));
        server.createContext("/v1/system/health", PegadosServer::health);
        server.createContext("/v1/system/manifest", PegadosServer::manifest);
        server.createContext("/", PegadosServer::notFound);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(1)));
        server.start();
        System.out.println("PEGADOS PLATFORM SERVER listening on " + port);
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
