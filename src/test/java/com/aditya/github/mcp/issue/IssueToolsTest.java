package com.aditya.github.mcp.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpHeaders;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.aditya.github.mcp.github.GitHubApiClient;
import com.aditya.github.mcp.github.GitHubProperties;
import com.aditya.github.mcp.github.GitHubResponse;
import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tool-level tests of {@code list_issues} (TASK-007 feature SDD §14.1: T-ISS-01 to T-ISS-09).
 */
class IssueToolsTest {

    private static final String NEXT_LINK =
            "<https://api.github.com/repositories/1/issues?state=open&per_page=30&page=2>; rel=\"next\", "
                    + "<https://api.github.com/repositories/1/issues?state=open&per_page=30&page=5>; rel=\"last\"";
    private static final String LAST_ONLY_LINK =
            "<https://api.github.com/repositories/1/issues?state=open&per_page=30&page=1>; rel=\"first\"";

    private GitHubApiClient client;
    private IssueTools tools;

    @BeforeEach
    void setUp() {
        client = mock(GitHubApiClient.class);
        tools = new IssueTools(client);
    }

    private static String fixture(String name) throws IOException {
        try (InputStream in = IssueToolsTest.class.getResourceAsStream("/github/" + name)) {
            assertNotNull(in, "fixture github/" + name + " not found");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static GitHubResponse response(String body, Map<String, List<String>> headers) {
        return new GitHubResponse(200, body, HttpHeaders.of(headers, (name, value) -> true));
    }

    private static JsonNode json(String text) {
        return JsonMapper.shared().readTree(text);
    }

    @Nested
    @DisplayName("list_issues")
    class ListIssues {

        @Test
        @DisplayName("T-ISS-01 page and perPage are sent as per_page and page, with the state")
        void pageAndPerPageSent() {
            when(client.getResponse(anyString())).thenReturn(response("[]", Map.of()));

            tools.listIssues("o", "r", "all", 3, 35);

            verify(client, times(1)).getResponse("/repos/o/r/issues?state=all&per_page=35&page=3");
            verifyNoMoreInteractions(client);
        }

        @Test
        @DisplayName("T-ISS-02 defaults: state open, perPage 30, page 1; exactly one request")
        void defaultsAndOneRequest() {
            when(client.getResponse(anyString())).thenReturn(response("[]", Map.of()));

            tools.listIssues("o", "r", null, null, null);

            verify(client, times(1)).getResponse("/repos/o/r/issues?state=open&per_page=30&page=1");
            verifyNoMoreInteractions(client);
        }

        @ParameterizedTest(name = "page={0}, perPage={1}")
        @CsvSource({
                "0, , Page must be 1 or greater",
                "-1, 10, Page must be 1 or greater",
                ", 0, perPage must be between 1 and 35",
                ", 36, perPage must be between 1 and 35",
                "0, 99, Page must be 1 or greater"})
        @DisplayName("T-ISS-03 invalid page or perPage is rejected before any GitHub call")
        void invalidPagingRejected(Integer page, Integer perPage, String message) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("o", "r", null, page, perPage));

            assertEquals(message, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("T-ISS-03 validation order: owner/repo, then state, then page, then perPage")
        void validationOrder() {
            assertEquals("Invalid owner or repository name", assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("a/b", "r", "merged", 0, 99)).getMessage());
            assertEquals("State must be open, closed, or all", assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("o", "r", "merged", 0, 99)).getMessage());
            assertEquals("Page must be 1 or greater", assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("o", "r", "open", 0, 99)).getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("T-ISS-04 hasNextPage is true only with Link rel=\"next\"")
        void hasNextPageFromLinkHeader() {
            when(client.getResponse(anyString())).thenReturn(response("[]", Map.of("Link", List.of(NEXT_LINK))));
            assertTrue(json(tools.listIssues("o", "r", null, null, null)).get("pagination").get("hasNextPage").booleanValue());

            when(client.getResponse(anyString())).thenReturn(response("[]", Map.of("Link", List.of(LAST_ONLY_LINK))));
            assertFalse(json(tools.listIssues("o", "r", null, null, null)).get("pagination").get("hasNextPage").booleanValue());

            when(client.getResponse(anyString())).thenReturn(response("[]", Map.of()));
            assertFalse(json(tools.listIssues("o", "r", null, null, null)).get("pagination").get("hasNextPage").booleanValue());
        }

        @Test
        @DisplayName("T-ISS-05 pull requests are removed; itemCount counts issues; excludedPullRequests counts PRs")
        void pullRequestsRemoved() throws IOException {
            when(client.getResponse(anyString())).thenReturn(response(fixture("repo-issues-page.json"), Map.of()));

            JsonNode result = json(tools.listIssues("o", "r", "all", null, null));

            assertEquals(2, result.get("items").size());
            assertEquals(12, result.get("items").get(0).get("number").intValue());
            assertEquals(10, result.get("items").get(1).get("number").intValue());
            assertEquals(2, result.get("pagination").get("itemCount").intValue());
            assertEquals(2, result.get("excludedPullRequests").intValue());
            assertEquals("all", result.get("filter").get("state").stringValue());
        }

        @Test
        @DisplayName("T-ISS-06 a page of only pull requests gives items [] and keeps hasNextPage")
        void onlyPullRequestsGivesEmptyItems() {
            when(client.getResponse(anyString())).thenReturn(response(
                    "[{\"number\":5,\"pull_request\":{}}]", Map.of("Link", List.of(NEXT_LINK))));

            JsonNode result = json(tools.listIssues("o", "r", null, null, null));

            assertEquals(0, result.get("items").size());
            assertEquals(0, result.get("pagination").get("itemCount").intValue());
            assertTrue(result.get("pagination").get("hasNextPage").booleanValue());
            assertEquals(1, result.get("excludedPullRequests").intValue());
        }

        @Test
        @DisplayName("T-ISS-07 an unexpected body fails with the fixed message")
        void unexpectedBody() {
            when(client.getResponse(anyString())).thenReturn(response("{\"message\":\"secret\"}", Map.of()));

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tools.listIssues("o", "r", null, null, null));

            assertEquals("Unexpected response from GitHub API.", ex.getMessage());
        }

        @ParameterizedTest(name = "[{0}] -> {1}")
        @CsvSource({"' CLOSED ', closed", "OPEN, open", "All, all"})
        @DisplayName("T-ISS-09 state is lower-cased with Locale.ROOT under a Turkish default locale")
        void stateUsesLocaleRoot(String state, String expected) {
            when(client.getResponse(anyString())).thenReturn(response("[]", Map.of()));
            Locale previous = Locale.getDefault();
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            try {
                tools.listIssues("o", "r", state, null, null);
            } finally {
                Locale.setDefault(previous);
            }

            verify(client).getResponse("/repos/o/r/issues?state=" + expected + "&per_page=30&page=1");
        }
    }

    @Nested
    @DisplayName("get_issue")
    class GetIssue {

        @Test
        @DisplayName("T-ISS-10 one request to /repos/{o}/{r}/issues/{n}; compact detail with all 14 fields")
        void compactDetail() throws IOException {
            when(client.get(anyString())).thenReturn(fixture("repo-issue.json"));

            JsonNode result = json(tools.getIssue("o", "r", 12));

            verify(client, times(1)).get("/repos/o/r/issues/12");
            verifyNoMoreInteractions(client);
            assertEquals(List.of("number", "title", "state", "author", "labels", "comments", "createdAt",
                    "updatedAt", "htmlUrl", "stateReason", "closedAt", "assignees", "milestone", "body"),
                    result.propertyNames().stream().toList());
            assertEquals("Synthetic milestone", result.get("milestone").stringValue());
            assertEquals(2, result.get("assignees").size());
        }

        @Test
        @DisplayName("T-ISS-11 a pull request number is rejected after one request, without its content")
        void pullRequestRejected() {
            when(client.get(anyString())).thenReturn(
                    "{\"number\":3,\"title\":\"secret pull request title\",\"pull_request\":{\"url\":\"x\"}}");

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.getIssue("o", "r", 3));

            assertEquals("Issue number refers to a pull request.", ex.getMessage());
            verify(client, times(1)).get("/repos/o/r/issues/3");
        }

        @Test
        @DisplayName("T-ISS-12 an unexpected body fails with the fixed message")
        void unexpectedBody() {
            when(client.get(anyString())).thenReturn("[1,2]");

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tools.getIssue("o", "r", 1));

            assertEquals("Unexpected response from GitHub API.", ex.getMessage());
        }

        @Test
        @DisplayName("T-ISS-12 an invalid issue number is still rejected before any request")
        void invalidNumberRejected() {
            assertEquals("Issue number must be positive", assertThrows(IllegalArgumentException.class,
                    () -> tools.getIssue("o", "r", 0)).getMessage());
            verifyNoInteractions(client);
        }
    }

    @Nested
    @DisplayName("list_issues end to end through GitHubApiClient and a stub server")
    class EndToEnd {

        private static final String TOKEN = "ghp_TASK007_stub_token_never_returned";

        @Test
        @DisplayName("T-ISS-08 real client: path, Authorization header, Link header; token absent from the result")
        void endToEnd() throws IOException {
            String body = fixture("repo-issues-page.json");
            AtomicReference<String> path = new AtomicReference<>();
            AtomicReference<String> authorization = new AtomicReference<>();
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                path.set(exchange.getRequestURI().toString());
                authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
                exchange.getResponseHeaders().set("Link", NEXT_LINK);
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            });
            server.start();
            try {
                GitHubProperties properties = new GitHubProperties();
                properties.setBaseUrl("http://localhost:" + server.getAddress().getPort());
                properties.setToken(TOKEN);
                properties.setConnectTimeout(Duration.ofSeconds(5));
                properties.setReadTimeout(Duration.ofSeconds(5));
                IssueTools realTools = new IssueTools(new GitHubApiClient(properties));

                String result = realTools.listIssues("example-owner", "example-repo", "all", 2, 10);

                assertEquals("/repos/example-owner/example-repo/issues?state=all&per_page=10&page=2", path.get());
                assertEquals("Bearer " + TOKEN, authorization.get());
                JsonNode json = json(result);
                assertEquals(2, json.get("items").size());
                assertTrue(json.get("pagination").get("hasNextPage").booleanValue());
                assertEquals(2, json.get("pagination").get("page").intValue());
                assertEquals(10, json.get("pagination").get("perPage").intValue());
                assertFalse(result.contains(TOKEN));
            } finally {
                server.stop(0);
            }
        }
    }
}
