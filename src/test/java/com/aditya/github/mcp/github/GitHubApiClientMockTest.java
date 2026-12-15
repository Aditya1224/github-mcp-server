
package com.aditya.github.mcp.github;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class GitHubApiClientMockTest {

    private HttpServer server;
    private GitHubApiClient client;

    @BeforeEach
    void setUp() throws IOException {

        server = HttpServer.create(
                new InetSocketAddress("localhost", 0), 0);

        server.createContext("/test", exchange -> {

            String path = exchange.getRequestURI().getPath();

            int statusCode;
            String responseBody = "{}";

            switch (path) {

                case "/test/success" -> {
                    statusCode = 200;
                    responseBody = "{\"message\":\"success\"}";
                }

                case "/test/unauthorized" -> {
                    statusCode = 401;
                    responseBody = "{\"message\":\"unauthorized\"}";
                }

                case "/test/forbidden" -> {
                    statusCode = 403;
                    responseBody = "{\"message\":\"forbidden\"}";
                    exchange.getResponseHeaders()
                            .set("X-RateLimit-Remaining", "10");
                }

                case "/test/not-found" -> {
                    statusCode = 404;
                    responseBody = "{\"message\":\"not found\"}";
                }

                case "/test/server-error" -> {
                    statusCode = 500;
                    responseBody = "{\"message\":\"server error\"}";
                }

                case "/test/primary-limit" -> {
                    statusCode = 403;
                    responseBody = "{\"message\":\"API rate limit exceeded\"}";
                    exchange.getResponseHeaders()
                            .set("X-RateLimit-Remaining", "0");
                    exchange.getResponseHeaders()
                            .set("X-RateLimit-Reset", "1790000000");
                }

                case "/test/secondary-limit" -> {
                    statusCode = 403;
                    responseBody = "{\"message\":\"secondary rate limit\"}";
                    exchange.getResponseHeaders()
                            .set("Retry-After", "30");
                }

                case "/test/too-many-requests" -> {
                    statusCode = 429;
                    responseBody = "{\"message\":\"too many requests\"}";
                    exchange.getResponseHeaders()
                            .set("Retry-After", "60");
                }

                default -> {
                    statusCode = 500;
                    responseBody = "{\"message\":\"server error\"}";
                }
            }

            byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(statusCode, response.length);

            try (var outputStream = exchange.getResponseBody()) {
                outputStream.write(response);
            }
        });

        server.start();

        GitHubProperties properties = new GitHubProperties();

        properties.setBaseUrl(
                "http://localhost:" + server.getAddress().getPort());

        properties.setToken("test-token");
        properties.setConnectTimeout(Duration.ofSeconds(5));
        properties.setReadTimeout(Duration.ofSeconds(5));

        client = new GitHubApiClient(properties);
    }

    @AfterEach
    void tearDown() {

        if (server != null) {
            server.stop(0);
        }
    }

    // HTTP success test

    @Test
    void shouldReturnResponseForHttp200() {

        String response = client.get("/test/success");

        assertEquals("{\"message\":\"success\"}", response);
    }

    // Authentication error test

    @Test
    void shouldThrowExceptionForHttp401() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.get("/test/unauthorized"));

        assertTrue(exception.getMessage().contains(
                "GitHub authentication failed"));
    }

    // Permission error test

    @Test
    void shouldThrowExceptionForHttp403() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.get("/test/forbidden"));

        assertTrue(exception.getMessage().contains(
                "GitHub access forbidden"));
    }

    // Resource not found test

    @Test
    void shouldThrowExceptionForHttp404() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> client.get("/test/not-found"));

        assertTrue(exception.getMessage().contains(
                "GitHub resource not found"));
    }

    // Server error test

    @Test
    void shouldThrowExceptionForHttp500() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.get("/test/server-error"));

        assertTrue(exception.getMessage().contains(
                "HTTP status: 500"));
    }

    // Primary rate limit test

    @Test
    void shouldDetectPrimaryRateLimit() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.get("/test/primary-limit"));

        assertTrue(exception.getMessage().contains(
                "GitHub API rate limit exceeded"));
    }

    // Secondary rate limit test

    @Test
    void shouldDetectSecondaryRateLimit() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.get("/test/secondary-limit"));

        assertTrue(exception.getMessage().contains(
                "Retry after 30 seconds"));
    }

    // HTTP 429 rate limit test

    @Test
    void shouldDetectHttp429RateLimit() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.get("/test/too-many-requests"));

        assertTrue(exception.getMessage().contains(
                "Retry after 60 seconds"));
    }

    // Permission error versus rate limit test

    @Test
    void shouldDistinguishPermissionErrorFromRateLimit() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.get("/test/forbidden"));

        assertTrue(exception.getMessage().contains(
                "Check token permissions"));
    }
}
