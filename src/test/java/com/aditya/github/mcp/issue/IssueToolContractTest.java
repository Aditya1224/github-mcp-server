package com.aditya.github.mcp.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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
}
