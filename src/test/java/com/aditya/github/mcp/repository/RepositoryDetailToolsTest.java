package com.aditya.github.mcp.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.aditya.github.mcp.github.GitHubApiClient;
import com.aditya.github.mcp.github.GitHubProperties;
import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tool-level tests of {@code get_repository} (TASK-008 feature SDD §14.1: T-GR-01 to T-GR-04).
 */
class RepositoryDetailToolsTest {

    private GitHubApiClient client;
    private RepositoryTools tools;

    @BeforeEach
    void setUp() {
        client = mock(GitHubApiClient.class);
        tools = new RepositoryTools(client);
    }

    private static String fixture() throws IOException {
        try (InputStream in = RepositoryDetailToolsTest.class.getResourceAsStream("/github/repo-detail.json")) {
            assertNotNull(in, "fixture github/repo-detail.json not found");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    @DisplayName("T-GR-01 one request to /repos/{owner}/{repo}; compact result with the 19 fields in order")
    void compactResult() throws IOException {
        when(client.get(anyString())).thenReturn(fixture());

        JsonNode result = JsonMapper.shared().readTree(tools.getRepository("example-owner", "example-repo"));

        verify(client, times(1)).get("/repos/example-owner/example-repo");
        verifyNoMoreInteractions(client);
        assertEquals(List.of("name", "fullName", "description", "visibility", "htmlUrl", "defaultBranch",
                "openIssuesCount", "updatedAt", "owner", "language", "topics", "homepage", "license", "fork",
                "archived", "stargazersCount", "forksCount", "createdAt", "pushedAt"),
                result.propertyNames().stream().toList());
        assertEquals("private", result.get("visibility").stringValue());
        assertEquals("MIT", result.get("license").stringValue());
    }

    @Test
    @DisplayName("T-GR-02 an unexpected body fails with the fixed message, without the body")
    void unexpectedBody() {
        when(client.get(anyString())).thenReturn("[{\"name\":\"secret\"}]");

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> tools.getRepository("o", "r"));

        assertEquals("Unexpected response from GitHub API.", ex.getMessage());
    }

    @ParameterizedTest(name = "owner [{0}], repo [{1}]")
    @CsvSource({"'', r, Owner and repository name are required", "a/b, r, Invalid owner or repository name"})
    @DisplayName("T-GR-03 validation is unchanged and makes no request")
    void validationUnchanged(String owner, String repo, String message) {
        assertEquals(message, assertThrows(IllegalArgumentException.class,
                () -> tools.getRepository(owner, repo)).getMessage());
        verifyNoInteractions(client);
    }

    @Test
    @DisplayName("T-GR-04 real client and stub server: path and Authorization header; token absent from the result")
    void endToEnd() throws IOException {
        String token = "ghp_TASK008_stub_token_never_returned";
        String body = fixture();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            path.set(exchange.getRequestURI().toString());
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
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
            properties.setToken(token);
            properties.setConnectTimeout(Duration.ofSeconds(5));
            properties.setReadTimeout(Duration.ofSeconds(5));

            String result = new RepositoryTools(new GitHubApiClient(properties))
                    .getRepository("example-owner", "example-repo");

            assertEquals("/repos/example-owner/example-repo", path.get());
            assertEquals("Bearer " + token, authorization.get());
            assertEquals("example-owner/example-repo",
                    JsonMapper.shared().readTree(result).get("fullName").stringValue());
            assertFalse(result.contains(token));
            assertFalse(result.contains("permissions"));
        } finally {
            server.stop(0);
        }
    }
}
