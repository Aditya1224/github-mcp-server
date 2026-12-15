package com.aditya.github.mcp.github;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.sun.net.httpserver.HttpServer;

/**
 * Tests for {@link GitHubApiClient#getResponse(String)} and for {@code get()} delegating to it
 * (TASK-002 implementation plan step 2: T-CLI-01 to T-CLI-04, T-SEC-02 client part).
 *
 * <p>Uses its own JDK {@link HttpServer} stub, in the style of {@code GitHubApiClientMockTest},
 * so that the existing test class stays unmodified.
 */
class GitHubApiClientResponseTest {

    private static final String TOKEN = "test-token";
    private static final String LINK_VALUE =
            "<https://api.github.com/user/repos?page=2&per_page=30>; rel=\"next\", "
            + "<https://api.github.com/user/repos?page=4&per_page=30>; rel=\"last\"";

    private HttpServer server;
    private GitHubApiClient client;
    private final Map<String, String> lastRequestHeaders = new ConcurrentHashMap<>();

    @BeforeEach
    void setUp() throws IOException {

        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);

        server.createContext("/r", exchange -> {

            lastRequestHeaders.clear();
            exchange.getRequestHeaders().forEach((name, values) ->
                    lastRequestHeaders.put(name.toLowerCase(), String.join(",", values)));

            String path = exchange.getRequestURI().getPath();
            int statusCode;
            String responseBody;

            switch (path) {
                case "/r/with-link" -> {
                    statusCode = 200;
                    responseBody = "[{\"name\":\"a\"}]";
                    exchange.getResponseHeaders().set("Link", LINK_VALUE);
                    exchange.getResponseHeaders().set("X-RateLimit-Remaining", "4999");
                }
                case "/r/no-link" -> {
                    statusCode = 200;
                    responseBody = "[]";
                }
                case "/r/unauthorized" -> {
                    statusCode = 401;
                    responseBody = "{\"message\":\"Bad credentials\"}";
                }
                case "/r/forbidden" -> {
                    statusCode = 403;
                    responseBody = "{\"message\":\"forbidden\"}";
                    exchange.getResponseHeaders().set("X-RateLimit-Remaining", "10");
                }
                case "/r/primary-limit" -> {
                    statusCode = 403;
                    responseBody = "{\"message\":\"API rate limit exceeded\"}";
                    exchange.getResponseHeaders().set("X-RateLimit-Remaining", "0");
                    exchange.getResponseHeaders().set("X-RateLimit-Reset", "1790000000");
                }
                case "/r/not-found" -> {
                    statusCode = 404;
                    responseBody = "{\"message\":\"Not Found\"}";
                }
                case "/r/too-many" -> {
                    statusCode = 429;
                    responseBody = "{\"message\":\"too many requests\"}";
                }
                case "/r/unprocessable" -> {
                    statusCode = 422;
                    responseBody = "{\"message\":\"Validation Failed\"}";
                }
                default -> {
                    statusCode = 500;
                    responseBody = "{\"message\":\"server error\"}";
                }
            }

            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (var out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });

        server.start();

        GitHubProperties properties = new GitHubProperties();
        properties.setBaseUrl("http://localhost:" + server.getAddress().getPort());
        properties.setToken(TOKEN);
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

    @Test
    @DisplayName("T-CLI-01 getResponse returns status 200, body and response headers including Link")
    void getResponseReturnsStatusBodyAndHeaders() {

        GitHubResponse response = client.getResponse("/r/with-link");

        assertEquals(200, response.statusCode());
        assertEquals("[{\"name\":\"a\"}]", response.body());
        assertNotNull(response.headers());
        assertEquals(List.of(LINK_VALUE), response.headers().allValues("link"));
        assertEquals(List.of(LINK_VALUE), response.headers().allValues("Link"), "header names are case-insensitive");
        assertEquals("4999", response.headers().firstValue("X-RateLimit-Remaining").orElseThrow());
    }

    @Test
    @DisplayName("T-CLI-01b without a Link header, headers are present and Link is absent")
    void getResponseWithoutLinkHeader() {

        GitHubResponse response = client.getResponse("/r/no-link");

        assertEquals(200, response.statusCode());
        assertEquals("[]", response.body());
        assertTrue(response.headers().allValues("link").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/r/unauthorized",
        "/r/forbidden",
        "/r/primary-limit",
        "/r/not-found",
        "/r/too-many",
        "/r/unprocessable",
        "/r/server-error"
    })
    @DisplayName("T-CLI-02 getResponse fails exactly like get: same exception type and message")
    void errorMappingIdenticalToGet(String endpoint) {

        RuntimeException fromGet = assertThrows(RuntimeException.class, () -> client.get(endpoint));
        RuntimeException fromGetResponse = assertThrows(RuntimeException.class, () -> client.getResponse(endpoint));

        assertEquals(fromGet.getClass(), fromGetResponse.getClass());
        assertEquals(fromGet.getMessage(), fromGetResponse.getMessage());
    }

    @Test
    @DisplayName("T-CLI-02b specific status mapping is preserved through getResponse")
    void specificMappingPreserved() {

        assertEquals("GitHub authentication failed. Check your token.",
                assertThrows(IllegalStateException.class, () -> client.getResponse("/r/unauthorized")).getMessage());
        assertEquals("GitHub access forbidden. Check token permissions.",
                assertThrows(IllegalStateException.class, () -> client.getResponse("/r/forbidden")).getMessage());
        assertTrue(assertThrows(IllegalStateException.class, () -> client.getResponse("/r/primary-limit"))
                .getMessage().startsWith("GitHub API rate limit exceeded."));
        assertTrue(assertThrows(IllegalStateException.class, () -> client.getResponse("/r/too-many"))
                .getMessage().startsWith("GitHub API rate limit exceeded."));
        assertEquals("GitHub resource not found.",
                assertThrows(IllegalArgumentException.class, () -> client.getResponse("/r/not-found")).getMessage());
        assertEquals("GitHub API request failed. HTTP status: 422",
                assertThrows(IllegalStateException.class, () -> client.getResponse("/r/unprocessable")).getMessage());
        assertEquals("GitHub API request failed. HTTP status: 500",
                assertThrows(IllegalStateException.class, () -> client.getResponse("/r/server-error")).getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/r/with-link", "/r/no-link"})
    @DisplayName("T-CLI-03 get(endpoint) returns exactly getResponse(endpoint).body()")
    void getEqualsGetResponseBody(String endpoint) {

        assertEquals(client.getResponse(endpoint).body(), client.get(endpoint));
    }

    @Test
    @DisplayName("T-CLI-04 both methods send Authorization, Accept, API version and User-Agent headers")
    void requestHeadersSent() {

        client.getResponse("/r/no-link");
        assertRequestHeaders();

        client.get("/r/no-link");
        assertRequestHeaders();
    }

    private void assertRequestHeaders() {
        assertEquals("Bearer " + TOKEN, lastRequestHeaders.get("authorization"));
        assertEquals("application/vnd.github+json", lastRequestHeaders.get("accept"));
        assertEquals("2022-11-28", lastRequestHeaders.get("x-github-api-version"));
        assertEquals("github-mcp-server", lastRequestHeaders.get("user-agent"));
    }

    @Test
    @DisplayName("T-SEC-02a the token never appears in GitHubResponse (response headers only)")
    void tokenNotInResponse() {

        GitHubResponse response = client.getResponse("/r/with-link");

        assertFalse(response.toString().contains(TOKEN));
        assertFalse(response.body().contains(TOKEN));
        assertTrue(response.headers().allValues("authorization").isEmpty());
        response.headers().map().values().forEach(values ->
                values.forEach(value -> assertFalse(value.contains(TOKEN))));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/r/unauthorized",
        "/r/forbidden",
        "/r/primary-limit",
        "/r/not-found",
        "/r/too-many",
        "/r/unprocessable",
        "/r/server-error"
    })
    @DisplayName("T-SEC-02b the token never appears in error messages")
    void tokenNotInErrors(String endpoint) {

        RuntimeException ex = assertThrows(RuntimeException.class, () -> client.getResponse(endpoint));

        assertFalse(String.valueOf(ex.getMessage()).contains(TOKEN));
        assertFalse(String.valueOf(ex).contains(TOKEN));
    }
}
