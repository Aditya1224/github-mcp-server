package com.aditya.github.mcp.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * {@code RepositoryMapper.toDetail} and {@code toJson(RepositoryDetail)} (TASK-008 feature SDD
 * §5.2, §14.1: T-DET-01 to T-DET-04). The fixture {@code github/repo-detail.json} is synthetic.
 */
class RepositoryDetailMapperTest {

    private final RepositoryMapper mapper = new RepositoryMapper();

    private static String fixture() throws IOException {
        try (InputStream in = RepositoryDetailMapperTest.class.getResourceAsStream("/github/repo-detail.json")) {
            assertNotNull(in, "fixture github/repo-detail.json not found");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    @DisplayName("T-DET-01 all 19 fields are mapped from a repository object")
    void mapsAllFields() throws IOException {
        RepositoryDetail detail = mapper.toDetail(fixture());

        assertEquals(new RepositorySummary("example-repo", "example-owner/example-repo",
                "Synthetic repository for tests.", "private", "https://github.com/example-owner/example-repo",
                "main", 3, "2026-12-14T09:00:00Z"), detail.summary());
        assertEquals("example-owner", detail.owner());
        assertEquals("Java", detail.language());
        assertEquals("https://example.com/docs", detail.homepage());
        assertEquals("MIT", detail.license());
        assertTrue(detail.fork());
        assertTrue(detail.archived());
        assertEquals(7, detail.stargazersCount());
        assertEquals(2, detail.forksCount());
        assertEquals("2026-12-01T10:00:00Z", detail.createdAt());
        assertEquals("2026-12-14T08:00:00Z", detail.pushedAt());
    }

    @Test
    @DisplayName("T-DET-01 topics keep only strings")
    void topicsKeepOnlyStrings() throws IOException {
        assertEquals(List.of("mcp", "requirements"), mapper.toDetail(fixture()).topics());
    }

    @Test
    @DisplayName("T-DET-01 RepositoryDetail has exactly the documented components")
    void recordComponents() {
        assertEquals(List.of("summary", "owner", "language", "topics", "homepage", "license", "fork", "archived",
                "stargazersCount", "forksCount", "createdAt", "pushedAt"),
                Arrays.stream(RepositoryDetail.class.getRecordComponents()).map(c -> c.getName()).toList());
    }

    @Test
    @DisplayName("T-DET-02 an empty object gives null, 0, false and []")
    void emptyObject() {
        RepositoryDetail detail = mapper.toDetail("{}");

        assertEquals(new RepositorySummary(null, null, null, null, null, null, 0, null), detail.summary());
        assertNull(detail.owner());
        assertNull(detail.language());
        assertEquals(List.of(), detail.topics());
        assertNull(detail.homepage());
        assertNull(detail.license());
        assertFalse(detail.fork());
        assertFalse(detail.archived());
        assertEquals(0, detail.stargazersCount());
        assertEquals(0, detail.forksCount());
        assertNull(detail.createdAt());
        assertNull(detail.pushedAt());
    }

    @Test
    @DisplayName("T-DET-02 JSON null and wrongly typed values give null, 0, false and []")
    void nullAndWrongTypes() {
        RepositoryDetail detail = mapper.toDetail("{\"owner\":\"text\",\"license\":null,\"topics\":\"mcp\","
                + "\"fork\":\"true\",\"archived\":1,\"stargazers_count\":\"7\",\"forks_count\":1.5,"
                + "\"language\":[],\"homepage\":{},\"pushed_at\":null,\"open_issues_count\":99999999999}");

        assertNull(detail.owner());
        assertNull(detail.license());
        assertEquals(List.of(), detail.topics());
        assertFalse(detail.fork());
        assertFalse(detail.archived());
        assertEquals(0, detail.stargazersCount());
        assertEquals(0, detail.forksCount());
        assertNull(detail.language());
        assertNull(detail.homepage());
        assertNull(detail.pushedAt());
        assertEquals(0, detail.summary().openIssuesCount());
    }

    @Test
    @DisplayName("T-DET-02 a license without spdx_id and an owner without login give null")
    void nestedObjectsWithoutField() {
        RepositoryDetail detail = mapper.toDetail("{\"owner\":{\"id\":1},\"license\":{\"key\":\"other\"}}");

        assertNull(detail.owner());
        assertNull(detail.license());
    }

    @ParameterizedTest(name = "body [{0}]")
    @ValueSource(strings = {"", "not json", "[{\"name\":\"secret\"}]", "\"secret\"", "null", "42"})
    @DisplayName("T-DET-03 anything but a JSON object fails with a fixed message, without the body")
    void rejectsUnexpectedBodies(String body) {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> mapper.toDetail(body));

        assertEquals("Unexpected response from GitHub API.", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    @DisplayName("T-DET-03 a null body fails with the fixed message")
    void nullBody() {
        assertEquals("Unexpected response from GitHub API.",
                assertThrows(IllegalStateException.class, () -> mapper.toDetail(null)).getMessage());
    }

    @Test
    @DisplayName("T-DET-04 the result serialises to exactly the documented JSON, in field order")
    void goldenJson() throws IOException {
        assertEquals("{\"name\":\"example-repo\",\"fullName\":\"example-owner/example-repo\","
                + "\"description\":\"Synthetic repository for tests.\",\"visibility\":\"private\","
                + "\"htmlUrl\":\"https://github.com/example-owner/example-repo\",\"defaultBranch\":\"main\","
                + "\"openIssuesCount\":3,\"updatedAt\":\"2026-12-14T09:00:00Z\",\"owner\":\"example-owner\","
                + "\"language\":\"Java\",\"topics\":[\"mcp\",\"requirements\"],\"homepage\":\"https://example.com/docs\","
                + "\"license\":\"MIT\",\"fork\":true,\"archived\":true,\"stargazersCount\":7,\"forksCount\":2,"
                + "\"createdAt\":\"2026-12-01T10:00:00Z\",\"pushedAt\":\"2026-12-14T08:00:00Z\"}",
                mapper.toJson(mapper.toDetail(fixture())));
    }

    @Test
    @DisplayName("T-DET-04 an empty object serialises nulls as JSON null and topics as []")
    void emptyObjectJson() {
        assertEquals("{\"name\":null,\"fullName\":null,\"description\":null,\"visibility\":null,\"htmlUrl\":null,"
                + "\"defaultBranch\":null,\"openIssuesCount\":0,\"updatedAt\":null,\"owner\":null,\"language\":null,"
                + "\"topics\":[],\"homepage\":null,\"license\":null,\"fork\":false,\"archived\":false,"
                + "\"stargazersCount\":0,\"forksCount\":0,\"createdAt\":null,\"pushedAt\":null}",
                mapper.toJson(mapper.toDetail("{}")));
    }

    @Test
    @DisplayName("T-DET-04 dropped GitHub fields never appear in the result")
    void droppedFieldsAbsent() throws IOException {
        String json = mapper.toJson(mapper.toDetail(fixture()));

        for (String dropped : List.of("permissions", "admin", "node_id", "\"id\"", "api.github.com", "parent",
                "upstream-owner", "source", "site_admin", "subscribers", "network", "watchers", "\"private\":", "size")) {
            assertFalse(json.contains(dropped), "result contains " + dropped);
        }
    }

    @Test
    @DisplayName("T-DET-04 NFR-01: a worst-case result stays under 4 KB")
    void worstCaseSize() {
        List<String> topics = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            topics.add("t".repeat(50));
        }
        RepositoryDetail detail = new RepositoryDetail(
                new RepositorySummary("r".repeat(100), "o".repeat(39) + "/" + "r".repeat(100), "d".repeat(350),
                        "private", "https://github.com/" + "o".repeat(39) + "/" + "r".repeat(100),
                        "b".repeat(100), Integer.MAX_VALUE, "2026-12-14T09:00:00Z"),
                "o".repeat(39), "Jupyter Notebook", topics, "h".repeat(255), "LicenseRef-" + "x".repeat(50),
                true, true, Integer.MAX_VALUE, Integer.MAX_VALUE, "2026-12-01T10:00:00Z", "2026-12-14T08:00:00Z");

        int bytes = mapper.toJson(detail).getBytes(StandardCharsets.UTF_8).length;

        assertTrue(bytes < 4 * 1024, "result size " + bytes + " bytes");
    }

    @Test
    @DisplayName("RepositoryDetail copies its topics; null topics become empty")
    void recordCopiesTopics() {
        RepositorySummary summary = new RepositorySummary(null, null, null, null, null, null, 0, null);
        List<String> topics = new ArrayList<>(List.of("a"));
        RepositoryDetail detail = new RepositoryDetail(summary, null, null, topics, null, null, false, false, 0, 0, null, null);
        topics.add("b");

        assertEquals(List.of("a"), detail.topics());
        assertEquals(List.of(), new RepositoryDetail(summary, null, null, null, null, null, false, false, 0, 0, null, null).topics());
    }
}
