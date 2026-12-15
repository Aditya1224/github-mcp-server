package com.aditya.github.mcp.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpHeaders;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import com.aditya.github.mcp.github.GitHubApiClient;
import com.aditya.github.mcp.github.GitHubProperties;
import com.aditya.github.mcp.github.GitHubResponse;
import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tests for the new {@code list_repositories} (TASK-002 feature SDD §14.3, §14.5:
 * T-TOOL-01 to T-TOOL-07, T-SEC-01).
 *
 * <p>The other three tools are covered by {@link RepositoryToolsBaselineTest}, which this
 * step does not modify.
 */
class RepositoryToolsTest {

    private static final String DEFAULT_ENDPOINT =
            "/user/repos?visibility=all&affiliation=owner&sort=full_name&direction=asc&per_page=30&page=1";

    private static final String TWO_REPOS = """
            [
              {"name":"alpha","full_name":"me/alpha","description":"A","visibility":"public",
               "html_url":"https://github.com/me/alpha","default_branch":"main","open_issues_count":2,
               "updated_at":"2026-12-01T00:00:00Z","owner":{"login":"me"},"permissions":{"admin":true}},
              {"name":"beta","full_name":"me/beta","description":null,"visibility":"private",
               "html_url":"https://github.com/me/beta","default_branch":"dev","open_issues_count":0,
               "updated_at":"2026-12-02T00:00:00Z"}
            ]
            """;

    private static final String NEXT_LINK =
            "<https://api.github.com/user/repos?page=2&per_page=30>; rel=\"next\", "
            + "<https://api.github.com/user/repos?page=3&per_page=30>; rel=\"last\"";

    private static HttpHeaders headers(Map<String, List<String>> values) {
        return HttpHeaders.of(values, (n, v) -> true);
    }

    private static JsonNode parse(String json) {
        return JsonMapper.shared().readTree(json);
    }

    // =========================================================
    // Unit tests with a mocked GitHubApiClient
    // =========================================================

    @Nested
    @DisplayName("list_repositories with a mocked client")
    class WithMockedClient {

        private GitHubApiClient client;
        private RepositoryTools tools;

        @BeforeEach
        void setUp() {
            client = mock(GitHubApiClient.class);
            when(client.getResponse(anyString()))
                    .thenReturn(new GitHubResponse(200, "[]", headers(Map.of())));
            tools = new RepositoryTools(client);
        }

        @Test
        @DisplayName("T-TOOL-01 no arguments: exactly one getResponse call with the default endpoint; get() is not used")
        void defaultsEndpoint() {
            tools.listRepositories(null, null, null);

            verify(client, times(1)).getResponse(DEFAULT_ENDPOINT);
            verifyNoMoreInteractions(client);
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
            "private|3|35|/user/repos?visibility=private&affiliation=owner&sort=full_name&direction=asc&per_page=35&page=3",
            "' Public '||1|/user/repos?visibility=public&affiliation=owner&sort=full_name&direction=asc&per_page=1&page=1",
            "ALL|2||/user/repos?visibility=all&affiliation=owner&sort=full_name&direction=asc&per_page=30&page=2",
            "''|1|30|/user/repos?visibility=all&affiliation=owner&sort=full_name&direction=asc&per_page=30&page=1"
        })
        @DisplayName("T-TOOL-02 arguments map to the exact endpoint")
        void argumentsToEndpoint(String visibility, Integer page, Integer perPage, String expected) {
            tools.listRepositories(visibility, page, perPage);

            verify(client, times(1)).getResponse(expected);
            verifyNoMoreInteractions(client);
        }

        @ParameterizedTest
        @ValueSource(strings = {" Public ", "PRIVATE", "All", "\tprivate\n"})
        @DisplayName("T-TOOL-03 the endpoint never contains 'type=' and never contains the raw user input")
        void noTypeAndNoRawInput(String visibility) {
            tools.listRepositories(visibility, 2, 5);

            ArgumentCaptor<String> endpoint = ArgumentCaptor.forClass(String.class);
            verify(client).getResponse(endpoint.capture());
            assertFalse(endpoint.getValue().contains("type="));
            assertFalse(endpoint.getValue().contains(visibility));
            assertTrue(endpoint.getValue().startsWith("/user/repos?visibility="));
            assertTrue(endpoint.getValue().matches("/user/repos\\?visibility=(public|private|all)"
                    + "&affiliation=owner&sort=full_name&direction=asc&per_page=\\d+&page=\\d+"));
        }

        @Test
        @DisplayName("T-TOOL-04 two repositories and rel=\"next\": items, pagination and filter are correct")
        void envelope() {
            when(client.getResponse(anyString()))
                    .thenReturn(new GitHubResponse(200, TWO_REPOS, headers(Map.of("Link", List.of(NEXT_LINK)))));

            JsonNode result = parse(tools.listRepositories("all", 1, 2));

            assertEquals(2, result.get("items").size());
            assertEquals("me/alpha", result.get("items").get(0).get("fullName").stringValue());
            assertEquals("private", result.get("items").get(1).get("visibility").stringValue());
            assertTrue(result.get("items").get(1).get("description").isNull());
            assertEquals(8, result.get("items").get(0).size(), "exactly eight fields per item");
            assertFalse(result.get("items").get(0).has("owner"));
            assertFalse(result.get("items").get(0).has("permissions"));

            JsonNode pagination = result.get("pagination");
            assertEquals(1, pagination.get("page").intValue());
            assertEquals(2, pagination.get("perPage").intValue());
            assertEquals(2, pagination.get("itemCount").intValue());
            assertTrue(pagination.get("hasNextPage").booleanValue());

            assertEquals("all", result.get("filter").get("visibility").stringValue());
            assertEquals("owner", result.get("filter").get("affiliation").stringValue());
        }

        @Test
        @DisplayName("T-TOOL-04b effective defaults and filter are echoed after defaults are applied")
        void effectiveValuesEchoed() {
            JsonNode result = parse(tools.listRepositories(" PRIVATE ", null, null));

            assertEquals(1, result.get("pagination").get("page").intValue());
            assertEquals(30, result.get("pagination").get("perPage").intValue());
            assertEquals("private", result.get("filter").get("visibility").stringValue());
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "internal|NULL|NULL|Visibility must be public, private, or all",
            "x|0|0|Visibility must be public, private, or all",
            "NULL|0|NULL|Page must be 1 or greater",
            "NULL|-5|NULL|Page must be 1 or greater",
            "NULL|0|500|Page must be 1 or greater",
            "NULL|NULL|0|perPage must be between 1 and 35",
            "NULL|NULL|36|perPage must be between 1 and 35",
            "NULL|NULL|100|perPage must be between 1 and 35"
        })
        @DisplayName("T-TOOL-05 invalid input: fixed message, checked in order, and no GitHub call")
        void invalidInput(String visibility, Integer page, Integer perPage, String message) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listRepositories(visibility, page, perPage));

            assertEquals(message, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("T-TOOL-06 empty page without Link: items [], itemCount 0, hasNextPage false (SDD §6.4)")
        void emptyPage() {
            String result = tools.listRepositories(null, 99, null);

            assertEquals("{\"items\":[],"
                    + "\"pagination\":{\"page\":99,\"perPage\":30,\"itemCount\":0,\"hasNextPage\":false},"
                    + "\"filter\":{\"visibility\":\"all\",\"affiliation\":\"owner\"}}", result);
        }

        @Test
        @DisplayName("T-TOOL-07a client exceptions propagate unchanged")
        void clientExceptionPropagates() {
            IllegalStateException failure = new IllegalStateException("GitHub authentication failed. Check your token.");
            when(client.getResponse(anyString())).thenThrow(failure);

            assertSame(failure, assertThrows(IllegalStateException.class,
                    () -> tools.listRepositories(null, null, null)));
        }

        @Test
        @DisplayName("T-TOOL-07b an unexpected response body gives the fixed message")
        void unexpectedBody() {
            when(client.getResponse(anyString()))
                    .thenReturn(new GitHubResponse(200, "{\"message\":\"not a list\"}", headers(Map.of())));

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tools.listRepositories(null, null, null));

            assertEquals("Unexpected response from GitHub API.", ex.getMessage());
        }
    }

    // =========================================================
    // End-to-end with the real GitHubApiClient and a stub server
    // =========================================================

    @Nested
    @DisplayName("list_repositories end to end with a stub GitHub server")
    class EndToEnd {

        private static final String TOKEN = "test-token";

        private HttpServer server;
        private RepositoryTools tools;
        private final AtomicReference<String> requestPathAndQuery = new AtomicReference<>();
        private final AtomicReference<String> authorization = new AtomicReference<>();
        private volatile int status = 200;
        private volatile String body = TWO_REPOS;
        private volatile String link = NEXT_LINK;

        @BeforeEach
        void setUp() throws IOException {
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                requestPathAndQuery.set(exchange.getRequestURI().getRawPath()
                        + "?" + exchange.getRequestURI().getRawQuery());
                authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
                if (link != null) {
                    exchange.getResponseHeaders().set("Link", link);
                }
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, bytes.length);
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
            tools = new RepositoryTools(new GitHubApiClient(properties));
        }

        @AfterEach
        void tearDown() {
            server.stop(0);
        }

        @Test
        @DisplayName("T-TOOL-08 the request reaching GitHub is exactly GET /user/repos with the documented query, "
                + "and the Link header drives hasNextPage")
        void requestAndLinkEndToEnd() {
            JsonNode result = parse(tools.listRepositories("private", 2, 10));

            assertEquals("/user/repos?visibility=private&affiliation=owner&sort=full_name&direction=asc"
                    + "&per_page=10&page=2", requestPathAndQuery.get());
            assertEquals("Bearer " + TOKEN, authorization.get());
            assertTrue(result.get("pagination").get("hasNextPage").booleanValue());
            assertEquals(2, result.get("pagination").get("itemCount").intValue());
        }

        @Test
        @DisplayName("T-TOOL-08b without a Link header, hasNextPage is false")
        void noLinkEndToEnd() {
            link = null;

            JsonNode result = parse(tools.listRepositories(null, null, null));

            assertFalse(result.get("pagination").get("hasNextPage").booleanValue());
        }

        @Test
        @DisplayName("T-SEC-01 the token never appears in a successful result")
        void tokenNotInResult() {
            body = TWO_REPOS.replace("\"A\"", "\"Bearer header was " + "redacted" + "\"");

            String result = tools.listRepositories(null, null, null);

            assertFalse(result.contains(TOKEN));
            assertFalse(result.contains("Authorization"));
        }

        @ParameterizedTest
        @ValueSource(ints = {401, 403, 404, 422, 429, 500})
        @DisplayName("T-SEC-01b the token never appears in error messages from GitHub failures")
        void tokenNotInErrors(int failureStatus) {
            status = failureStatus;
            body = "{\"message\":\"failure\"}";
            link = null;

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> tools.listRepositories(null, null, null));

            assertFalse(String.valueOf(ex).contains(TOKEN));
        }
    }
}
