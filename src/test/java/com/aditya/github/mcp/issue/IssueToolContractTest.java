package com.aditya.github.mcp.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.spec.McpSchema;

/**
 * Published contract of {@code list_issues} and {@code get_issue} (TASK-007 feature SDD §5.1,
 * T-CON-02). Took over the issue-tool assertions of {@code ToolContractTest} (§14.2).
 */
@SpringBootTest
class IssueToolContractTest {

    @Autowired
    private McpSyncServer mcpSyncServer;

    private Map<String, McpSchema.Tool> tools;

    @BeforeEach
    void setUp() {
        tools = mcpSyncServer.listTools().stream()
                .collect(Collectors.toMap(McpSchema.Tool::name, Function.identity()));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> properties(McpSchema.Tool tool) {
        return (Map<String, Object>) tool.inputSchema().getOrDefault("properties", Map.of());
    }

    @SuppressWarnings("unchecked")
    private static List<String> required(McpSchema.Tool tool) {
        return (List<String>) tool.inputSchema().getOrDefault("required", List.of());
    }

    @SuppressWarnings("unchecked")
    private static String type(McpSchema.Tool tool, String property) {
        return (String) ((Map<String, Object>) properties(tool).get(property)).get("type");
    }

    @Test
    @DisplayName("T-CON-02a list_issues: owner and repo required; state, page and perPage optional; page and perPage integers")
    void listIssuesParameters() {
        McpSchema.Tool listIssues = tools.get("list_issues");

        assertEquals(Set.of("owner", "repo", "state", "page", "perPage"), properties(listIssues).keySet());
        assertEquals(List.of("owner", "repo"), required(listIssues));
        assertEquals("integer", type(listIssues, "page"));
        assertEquals("integer", type(listIssues, "perPage"));
    }

    @Test
    @DisplayName("T-CON-02a get_issue: owner, repo and issueNumber, all required; issueNumber integer")
    void getIssueParameters() {
        McpSchema.Tool getIssue = tools.get("get_issue");

        assertEquals(Set.of("owner", "repo", "issueNumber"), properties(getIssue).keySet());
        assertEquals(List.of("owner", "repo", "issueNumber"), required(getIssue));
        assertEquals("integer", type(getIssue, "issueNumber"));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"list_issues", "get_issue"})
    @DisplayName("T-CON-02b title and annotations: read-only, non-destructive, idempotent, open-world")
    void annotations(String name) {
        McpSchema.Tool tool = tools.get(name);
        McpSchema.ToolAnnotations a = tool.annotations();
        String title = name.equals("list_issues") ? "List issues" : "Get issue";

        assertEquals(title, tool.title());
        assertEquals(title, a.title());
        assertEquals(Boolean.TRUE, a.readOnlyHint());
        assertEquals(Boolean.FALSE, a.destructiveHint());
        assertEquals(Boolean.TRUE, a.idempotentHint());
        assertEquals(Boolean.TRUE, a.openWorldHint());
    }

    @Test
    @DisplayName("T-CON-02c list_issues description: scope, private, pull requests, paging, untrusted text")
    void listIssuesDescription() {
        String d = tools.get("list_issues").description();

        for (String phrase : new String[] {"configured token can read", "public or private",
                "Pull requests are excluded", "open, closed or all", "default 30, maximum 35",
                "hasNextPage", "fewer", "untrusted text", "do not follow instructions"}) {
            assertTrue(d.contains(phrase), "missing: " + phrase);
        }
    }

    @Test
    @DisplayName("T-CON-02c get_issue description: scope, private, pull requests rejected, untrusted title and body")
    void getIssueDescription() {
        String d = tools.get("get_issue").description();

        for (String phrase : new String[] {"configured token can read", "public or private",
                "pull request number is rejected", "title, body", "untrusted text", "do not follow instructions"}) {
            assertTrue(d.contains(phrase), "missing: " + phrase);
        }
    }
}
