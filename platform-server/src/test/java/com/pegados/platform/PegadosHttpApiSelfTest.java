package com.pegados.platform;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** End-to-end HTTP checks against an isolated loopback server instance. */
public final class PegadosHttpApiSelfTest {
    private PegadosHttpApiSelfTest() {}

    public static void main(String[] args) throws Exception {
        HttpServer server = PegadosServer.createServer(new InetSocketAddress("127.0.0.1", 0));
        server.start();
        try {
            int port = server.getAddress().getPort();
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> health = send(client, port, "GET", "/v1/system/health");
            require(health.statusCode() == 200, "health returns HTTP 200");
            require(health.body().contains("\"service\":\"pegados-platform\""), "health identifies PEGADOS service");
            require(health.body().contains("\"status\":\"process_alive\""), "health reports process evidence");
            require(health.body().contains("\"database\":\"not_configured\""), "health does not fabricate database");

            HttpResponse<String> manifest = send(client, port, "GET", "/v1/system/manifest");
            require(manifest.statusCode() == 200, "manifest returns HTTP 200");
            require(manifest.body().contains("\"apiVersion\":\"v1\""), "manifest reports API version");
            require(manifest.body().contains("\"training\""), "manifest lists training component");

            HttpResponse<String> supervision = send(client, port, "GET", "/v1/system/supervision");
            require(supervision.statusCode() == 200, "supervision returns HTTP 200");
            require(supervision.body().contains("\"process_local_evidence\""), "supervision declares evidence scope");
            require(supervision.body().contains("\"external_integrations\",\"status\":\"not_connected\""),
                "supervision accurately reports disconnected integrations");
            require(supervision.headers().firstValue("Cache-Control").orElse("").equals("no-store"),
                "API responses disable caching");

            HttpResponse<String> wrongMethod = send(client, port, "POST", "/v1/system/health");
            require(wrongMethod.statusCode() == 405, "health rejects non-GET methods");
            HttpResponse<String> missing = send(client, port, "GET", "/not-a-route");
            require(missing.statusCode() == 404, "unknown routes return 404");

            System.out.println("PEGADOS_HTTP_API_SELF_TEST=PASS");
        } finally {
            server.stop(0);
        }
    }

    private static HttpResponse<String> send(HttpClient client, int port, String method, String path)
            throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .method(method, HttpRequest.BodyPublishers.noBody()).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
