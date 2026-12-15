package com.aditya.github.mcp.github;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.sun.net.httpserver.HttpServer;

/**
 * Baseline regression tests for {@link GitHubApiClient} (TASK-006 plan step 1).
 *
 * <p>Pins the behaviour that TASK-006 must not change: the statuses that are sent exactly
 * once and the exact message of every error. Written before the retry change and kept
 * unchanged afterwards (testing-standards §4).
 */
class GitHubApiClientBaselineTest {

    private HttpServer server;
    private GitHubApiClient client;
    private final AtomicInteger requests = new AtomicInteger();

    private volatile int status;
    private volatile String body;
    private volatile Map<String, String> headers;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            headers.forEach((name, value) -> exchange.getResponseHeaders().set(name, value));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();

        GitHubProperties properties = new GitHubProperties();
        properties.setBaseUrl("http://localhost:" + server.getAddress().getPort());
        properties.setToken("test-token");
        properties.setConnectTimeout(Duration.ofSeconds(5));
        properties.setReadTimeout(Duration.ofSeconds(5));
        client = new GitHubApiClient(properties);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void respond(int status, String body, Map<String, String> headers) {
        this.status = status;
        this.body = body;
        this.headers = headers;
    }

    @Test
    @DisplayName("T-BASE-01 200 returns the body after exactly one request")
    void successIsSentOnce() {
        respond(200, "{\"ok\":true}", Map.of());

        assertEquals("{\"ok\":true}", client.get("/x"));
        assertEquals(1, requests.get());
    }

    static Stream<Arguments> errors() {
        return Stream.of(
                Arguments.of("401", 401, "{}", Map.of(),
                        IllegalStateException.class,
                        "GitHub authentication failed. Check your token."),
                Arguments.of("403 forbidden", 403, "{}", Map.of("X-RateLimit-Remaining", "10"),
                        IllegalStateException.class,
                        "GitHub access forbidden. Check token permissions."),
                Arguments.of("404", 404, "{}", Map.of(),
                        IllegalArgumentException.class,
                        "GitHub resource not found."),
                Arguments.of("500", 500, "{}", Map.of(),
                        IllegalStateException.class,
                        "GitHub API request failed. HTTP status: 500"),
                Arguments.of("429 Retry-After seconds", 429, "{}", Map.of("Retry-After", "60"),
                        IllegalStateException.class,
                        "GitHub API rate limit exceeded. Retry after 60 seconds."),
                Arguments.of("403 secondary limit Retry-After seconds", 403, "{\"message\":\"secondary rate limit\"}",
                        Map.of("Retry-After", "30"),
                        IllegalStateException.class,
                        "GitHub API rate limit exceeded. Retry after 30 seconds."),
                Arguments.of("403 primary limit with reset", 403, "{}",
                        Map.of("X-RateLimit-Remaining", "0", "X-RateLimit-Reset", "1790000000"),
                        IllegalStateException.class,
                        "GitHub API rate limit exceeded. Retry after 2026-09-21T14:13:20Z UTC."),
                Arguments.of("403 primary limit with invalid reset", 403, "{}",
                        Map.of("X-RateLimit-Remaining", "0", "X-RateLimit-Reset", "abc"),
                        IllegalStateException.class,
                        "GitHub API rate limit exceeded. Wait before retrying. Reset header is invalid."),
                Arguments.of("429 without headers", 429, "{}", Map.of(),
                        IllegalStateException.class,
                        "GitHub API rate limit exceeded. Wait at least 60 seconds before retrying."),
                Arguments.of("403 secondary limit without headers", 403, "{\"message\":\"Secondary Rate Limit\"}",
                        Map.of(),
                        IllegalStateException.class,
                        "GitHub API rate limit exceeded. Wait at least 60 seconds before retrying."));
    }

    @ParameterizedTest(name = "T-BASE-01/02 {0}: one request, exact message")
    @MethodSource("errors")
    void errorIsSentOnceWithExactMessage(String name, int status, String body, Map<String, String> headers,
            Class<? extends RuntimeException> type, String message) {
        respond(status, body, headers);

        RuntimeException ex = assertThrows(type, () -> client.getResponse("/x"));

        assertEquals(message, ex.getMessage());
        assertEquals(1, requests.get(), "requests sent");
    }
}
