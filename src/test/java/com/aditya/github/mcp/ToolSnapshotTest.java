package com.aditya.github.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.spec.McpSchema;
import tools.jackson.databind.json.JsonMapper;

/**
 * Snapshot of everything MCP clients receive from {@code tools/list}
 * (TASK-005 feature SDD §14, T-SNAP-01).
 *
 * <p>The expected file {@code src/test/resources/contract/tools-list.json} was generated
 * from the code before the TASK-005 package move. Tools are sorted by name and map keys
 * are sorted, so the order in which tool classes register does not matter.
 *
 * <p>On a mismatch the actual snapshot is written to
 * {@code target/tool-snapshot/tools-list.json}. A story that changes a tool on purpose
 * replaces the expected file with it, and its SDD records the change.
 */
@SpringBootTest
class ToolSnapshotTest {

    private static final String EXPECTED = "/contract/tools-list.json";
    private static final Path ACTUAL = Path.of("target", "tool-snapshot", "tools-list.json");

    @Autowired
    private McpSyncServer mcpSyncServer;

    @Test
    @DisplayName("T-SNAP-01: published tools/list equals the stored snapshot")
    void publishedToolsMatchSnapshot() throws IOException {
        String actual = snapshot(mcpSyncServer.listTools());
        Files.createDirectories(ACTUAL.getParent());
        Files.writeString(ACTUAL, actual, StandardCharsets.UTF_8);

        String expected;
        try (InputStream in = getClass().getResourceAsStream(EXPECTED)) {
            assertNotNull(in, "Snapshot " + EXPECTED + " missing; actual written to " + ACTUAL);
            expected = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertEquals(normalise(expected), normalise(actual),
                "tools/list differs from the snapshot; actual written to " + ACTUAL);
    }

    private static String snapshot(List<McpSchema.Tool> tools) {
        List<Map<String, Object>> entries = new ArrayList<>();
        tools.stream()
                .sorted(Comparator.comparing(McpSchema.Tool::name))
                .forEach(tool -> entries.add(entry(tool)));
        return JsonMapper.shared().writerWithDefaultPrettyPrinter().writeValueAsString(entries);
    }

    private static Map<String, Object> entry(McpSchema.Tool tool) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("name", tool.name());
        entry.put("title", tool.title());
        entry.put("description", tool.description());
        entry.put("inputSchema", sorted(tool.inputSchema()));
        entry.put("outputSchema", sorted(tool.outputSchema()));
        entry.put("annotations", annotations(tool.annotations()));
        entry.put("meta", sorted(tool.meta()));
        entry.put("icons", tool.icons() == null ? null : tool.icons().size());
        return entry;
    }

    private static Map<String, Object> annotations(McpSchema.ToolAnnotations a) {
        if (a == null) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("title", a.title());
        map.put("readOnlyHint", a.readOnlyHint());
        map.put("destructiveHint", a.destructiveHint());
        map.put("idempotentHint", a.idempotentHint());
        map.put("openWorldHint", a.openWorldHint());
        map.put("returnDirect", a.returnDirect());
        return map;
    }

    @SuppressWarnings("unchecked")
    private static Object sorted(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new TreeMap<>();
            map.forEach((k, v) -> result.put(String.valueOf(k), sorted(v)));
            return result;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(ToolSnapshotTest::sorted).toList();
        }
        return value;
    }

    private static String normalise(String json) {
        return json.replace("\r\n", "\n").strip();
    }
}
