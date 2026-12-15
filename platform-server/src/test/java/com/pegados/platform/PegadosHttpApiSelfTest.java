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
        String readToken = "test-supervision-token-" + "x".repeat(48);
        HttpServer server = PegadosServer.createServer(new InetSocketAddress("127.0.0.1", 0), readToken);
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
            require(!manifest.body().contains("\"components\""), "public manifest does not disclose private module inventory");
            require(!manifest.body().contains("\"control\""), "public manifest does not expose CONTROL module name");
            require(!manifest.body().contains("\"training\""), "public manifest does not expose internal modules");

            HttpResponse<String> deniedSupervision = send(client, port, "GET", "/v1/system/supervision");
            require(deniedSupervision.statusCode() == 401, "supervision rejects requests without bearer token");
            HttpResponse<String> wrongToken = send(client, port, "GET", "/v1/system/supervision", "wrong-token");
            require(wrongToken.statusCode() == 401, "supervision rejects an incorrect bearer token");
            HttpResponse<String> supervision = send(client, port, "GET", "/v1/system/supervision", readToken);
            require(supervision.statusCode() == 200, "supervision accepts configured read token");
            require(supervision.body().contains("\"process_local_evidence\""), "supervision declares evidence scope");
            require(supervision.body().contains("\"id\":\"audit\",\"status\":\"local_component_only\""),
                "supervision reports healthy local audit component without claiming production tamper protection");
            require(supervision.body().contains("\"external_integrations\",\"status\":\"not_connected\""),
                "supervision accurately reports disconnected integrations");
            require(supervision.headers().firstValue("Cache-Control").orElse("").equals("no-store"),
                "API responses disable caching");

            HttpResponse<String> coreDenied = send(client, port, "GET", "/v1/core/overview");
            require(coreDenied.statusCode() == 401, "CORE overview requires authenticated read token");
            HttpResponse<String> coreOverview = send(client, port, "GET", "/v1/core/overview", readToken);
            require(coreOverview.statusCode() == 200, "CORE overview returns HTTP 200 with owner read token");
            require(coreOverview.body().contains("\"id\":\"1\""), "CORE overview uses domain IDs expected by Android client");
            require(coreOverview.body().contains("\"status\":\"online\""), "CORE marks only its verified API process online");
            require(coreOverview.body().contains("BASE DE DATOS NO CONFIGURADA"), "CORE does not fabricate database readiness");
            require(coreOverview.body().contains("\"metrics\""), "CORE overview exposes process metrics");
            require(coreOverview.body().contains("\"uptimeMs\""), "CORE overview exposes measured process uptime");
            require(coreOverview.body().contains("\"requestsObserved\":7"), "CORE counts all seven requests received before and including overview");
            require(coreOverview.body().contains("\"heapUsedBytes\""), "CORE overview exposes measured JVM heap use");

            HttpResponse<String> coreEvents = send(client, port, "GET", "/v1/core/events", readToken);
            require(coreEvents.statusCode() == 200 && coreEvents.body().contains("\"domain_id\":\"server\""),
                "CORE event endpoint returns persisted server audit events");
            require(coreEvents.body().contains("\"state\":\"success\""),
                "CORE event history exposes recorded successful HTTP requests");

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
        return send(client, port, method, path, null);
    }

    private static HttpResponse<String> send(HttpClient client, int port, String method, String path,
                                             String bearerToken) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (bearerToken != null) builder.header("Authorization", "Bearer " + bearerToken);
        HttpRequest request = builder.method(method, HttpRequest.BodyPublishers.noBody()).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
