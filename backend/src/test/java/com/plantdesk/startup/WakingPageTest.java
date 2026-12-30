package com.plantdesk.startup;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

class WakingPageTest {

    private final HttpClient client = HttpClient.newHttpClient();

    @AfterEach
    void stop() {
        WakingPage.stop();
    }

    @Test
    void visitorsGetAPageAndHealthChecksDoNotPass() throws Exception {
        int port = WakingPage.start(0);

        HttpResponse<String> page = get(port, "/work-orders");
        assertThat(page.statusCode()).isEqualTo(503);
        assertThat(page.body()).contains("PlantDesk is starting");

        HttpResponse<String> health = get(port, "/actuator/health");
        assertThat(health.statusCode()).isEqualTo(503);
        assertThat(health.body()).isEmpty();
    }

    @Test
    void stoppingFreesThePortForTomcat() throws Exception {
        int port = WakingPage.start(0);
        get(port, "/");

        WakingPage.stop();

        try (ServerSocket taken = new ServerSocket(port)) {
            assertThat(taken.isBound()).isTrue();
        }
    }

    private HttpResponse<String> get(int port, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
