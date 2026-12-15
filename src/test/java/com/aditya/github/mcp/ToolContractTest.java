package com.aditya.github.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
 * Contract test for the tool definitions MCP clients receive from {@code tools/list}
 * (TASK-002 feature SDD §14.4, T-CON-01; implementation plan step 7.1).
 *
 * <p>Reads the registered tools in-process from the {@link McpSyncServer} bean
 * (found in plan step 0.4), so the published schema, description and annotations are
 * checked on every build instead of only by a manual STDIO probe.
 */
@SpringBootTest
class ToolContractTest {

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
    @DisplayName("exactly the four expected tools are registered")
    void fourTools() {
        assertEquals(Set.of("list_repositories", "get_repository", "list_issues", "get_issue"), tools.keySet());
    }

    @Test
    @DisplayName("T-CON-01a list_repositories: visibility, page and perPage, none required, no owner (AC-02)")
    void listRepositoriesSchema() {
        McpSchema.Tool tool = tools.get("list_repositories");

        assertEquals(Set.of("visibility", "page", "perPage"), properties(tool).keySet());
        assertTrue(required(tool).isEmpty(), "no parameter may be required");
        assertFalse(properties(tool).containsKey("owner"));
        assertEquals("string", type(tool, "visibility"));
        assertEquals("integer", type(tool, "page"));
        assertEquals("integer", type(tool, "perPage"));
    }

    @Test
    @DisplayName("T-CON-01b list_repositories description states scope, private data, limits and untrusted text (AC-11)")
    void listRepositoriesDescription() {
        String description = tools.get("list_repositories").description();

        assertTrue(description.contains("owned by the authenticated GitHub user"));
        assertTrue(description.contains("including private repositories"));
        assertTrue(description.contains("maximum 35"));
        assertTrue(description.contains("hasNextPage"));
        assertTrue(description.contains("untrusted"));
        assertFalse(description.toLowerCase().contains("list public"));
    }

    @Test
    @DisplayName("T-CON-01c list_repositories title and annotations: read-only, non-destructive, idempotent (step 6)")
    void listRepositoriesAnnotations() {
        McpSchema.Tool tool = tools.get("list_repositories");
        McpSchema.ToolAnnotations annotations = tool.annotations();

        assertEquals("List my repositories", tool.title());
        assertNotNull(annotations);
        assertEquals("List my repositories", annotations.title());
        assertEquals(Boolean.TRUE, annotations.readOnlyHint());
        assertEquals(Boolean.FALSE, annotations.destructiveHint());
        assertEquals(Boolean.TRUE, annotations.idempotentHint());
        assertEquals(Boolean.TRUE, annotations.openWorldHint());
    }

    @Test
    @DisplayName("regression: the other three tools keep their published parameters, required lists and descriptions")
    void otherToolsUnchanged() {
        McpSchema.Tool getRepository = tools.get("get_repository");
        assertEquals(Set.of("owner", "repo"), properties(getRepository).keySet());
        assertEquals(List.of("owner", "repo"), required(getRepository));
        assertEquals("Get details of a specific public GitHub repository", getRepository.description());

        McpSchema.Tool listIssues = tools.get("list_issues");
        assertEquals(Set.of("owner", "repo", "state"), properties(listIssues).keySet());
        assertEquals(List.of("owner", "repo"), required(listIssues));
        assertEquals("List issues from a GitHub repository", listIssues.description());

        McpSchema.Tool getIssue = tools.get("get_issue");
        assertEquals(Set.of("owner", "repo", "issueNumber"), properties(getIssue).keySet());
        assertEquals(List.of("owner", "repo", "issueNumber"), required(getIssue));
        assertEquals("integer", type(getIssue, "issueNumber"));
        assertEquals("Get details of a specific GitHub issue", getIssue.description());
    }
}
