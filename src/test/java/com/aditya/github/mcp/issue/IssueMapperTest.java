package com.aditya.github.mcp.issue;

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

import com.aditya.github.mcp.pagination.PageInfo;
import com.aditya.github.mcp.pagination.PageRequest;

/**
 * {@link IssueMapper} (TASK-007 feature SDD §5.2, §5.3, §14.1: T-MAP-01 to T-MAP-05).
 * Fixtures under {@code src/test/resources/github/} are synthetic.
 */
class IssueMapperTest {

    private final IssueMapper mapper = new IssueMapper();

    private static String fixture(String name) throws IOException {
        try (InputStream in = IssueMapperTest.class.getResourceAsStream("/github/" + name)) {
            assertNotNull(in, "fixture github/" + name + " not found");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    @DisplayName("T-MAP-01 all nine summary fields are mapped from an issues page, in order")
    void mapsSummaryFields() throws IOException {
        IssueMapper.IssueList list = mapper.toSummaries(fixture("repo-issues-page.json"));

        assertEquals(2, list.issues().size());
        assertEquals(new IssueSummary(12, "Synthetic issue with two labels", "open", "example-user",
                List.of("bug", "help wanted"), 3, "2026-12-01T10:00:00Z", "2026-12-14T09:00:00Z",
                "https://github.com/example-owner/example-repo/issues/12"), list.issues().get(0));
        assertEquals(10, list.issues().get(1).number());
    }

    @Test
    @DisplayName("T-MAP-02 pull requests are removed and counted")
    void pullRequestsRemovedAndCounted() throws IOException {
        IssueMapper.IssueList list = mapper.toSummaries(fixture("repo-issues-page.json"));

        assertEquals(2, list.excludedPullRequests());
        assertEquals(List.of(12, 10), list.issues().stream().map(IssueSummary::number).toList());
    }

    @Test
    @DisplayName("T-MAP-02 a page of only pull requests maps to no issues")
    void onlyPullRequests() {
        IssueMapper.IssueList list = mapper.toSummaries("[{\"number\":1,\"pull_request\":{}},{\"number\":2,\"pull_request\":{}}]");

        assertTrue(list.issues().isEmpty());
        assertEquals(2, list.excludedPullRequests());
    }

    @Test
    @DisplayName("T-MAP-02 \"pull_request\": null is not a pull request")
    void nullPullRequestFieldIsAnIssue() {
        IssueMapper.IssueList list = mapper.toSummaries("[{\"number\":1,\"pull_request\":null}]");

        assertEquals(1, list.issues().size());
        assertEquals(0, list.excludedPullRequests());
    }

    @Test
    @DisplayName("T-MAP-02 labels: objects give their name, plain strings are kept, anything else is skipped")
    void labelShapes() throws IOException {
        IssueMapper.IssueList list = mapper.toSummaries(fixture("repo-issues-page.json"));

        assertEquals(List.of("legacy-label", "docs"), list.issues().get(1).labels());
    }

    @Test
    @DisplayName("T-MAP-02 missing, JSON-null and wrongly typed fields become null, 0 or an empty list")
    void missingNullAndWrongTypes() {
        IssueMapper.IssueList list = mapper.toSummaries(
                "[{}, {\"number\":\"7\",\"title\":5,\"user\":null,\"labels\":{},\"comments\":1.5,"
                        + "\"created_at\":null,\"html_url\":[]}, {\"user\":\"text\",\"number\":99999999999}]");

        IssueSummary empty = new IssueSummary(0, null, null, null, List.of(), 0, null, null, null);
        assertEquals(List.of(empty, empty, empty), list.issues());
    }

    @Test
    @DisplayName("T-MAP-03 get_issue detail: summary fields plus stateReason, closedAt, assignees, milestone and body")
    void mapsDetail() throws IOException {
        IssueDetail detail = mapper.toDetail(fixture("repo-issue.json"));

        assertEquals(12, detail.summary().number());
        assertEquals("closed", detail.summary().state());
        assertEquals("completed", detail.stateReason());
        assertEquals("2026-12-14T09:00:00Z", detail.closedAt());
        assertEquals(List.of("example-user", "helper-user"), detail.assignees());
        assertEquals("Synthetic milestone", detail.milestone());
        assertEquals("Synthetic body.\nSecond line with \"quotes\".", detail.body());
    }

    @Test
    @DisplayName("T-MAP-03 an issue with no milestone, assignees or body gives null, [] and null")
    void detailWithoutOptionalFields() {
        IssueDetail detail = mapper.toDetail("{\"number\":3,\"milestone\":null,\"assignees\":null,\"body\":null}");

        assertNull(detail.milestone());
        assertEquals(List.of(), detail.assignees());
        assertNull(detail.body());
    }

    @Test
    @DisplayName("T-MAP-03 a pull request number is rejected with a fixed message")
    void detailRejectsPullRequest() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> mapper.toDetail("{\"number\":3,\"title\":\"secret PR title\",\"pull_request\":{}}"));

        assertEquals("Issue number refers to a pull request.", ex.getMessage());
    }

    @Test
    @DisplayName("T-MAP-03 the records have exactly the documented components")
    void recordComponents() {
        assertEquals(List.of("number", "title", "state", "author", "labels", "comments", "createdAt", "updatedAt", "htmlUrl"),
                Arrays.stream(IssueSummary.class.getRecordComponents()).map(c -> c.getName()).toList());
        assertEquals(List.of("summary", "stateReason", "closedAt", "assignees", "milestone", "body"),
                Arrays.stream(IssueDetail.class.getRecordComponents()).map(c -> c.getName()).toList());
    }

    @ParameterizedTest(name = "body [{0}]")
    @ValueSource(strings = {"", "not json", "{\"message\":\"secret body text\"}", "[1, 2]", "[\"text\"]", "null", "42"})
    @DisplayName("T-MAP-04 list: anything but a JSON array of objects fails with a fixed message, without the body")
    void listRejectsUnexpectedBodies(String body) {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> mapper.toSummaries(body));

        assertEquals("Unexpected response from GitHub API.", ex.getMessage());
        assertNull(ex.getCause());
    }

    @ParameterizedTest(name = "body [{0}]")
    @ValueSource(strings = {"", "not json", "[{\"number\":1}]", "\"secret\"", "null", "42"})
    @DisplayName("T-MAP-04 detail: anything but a JSON object fails with a fixed message, without the body")
    void detailRejectsUnexpectedBodies(String body) {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> mapper.toDetail(body));

        assertEquals("Unexpected response from GitHub API.", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    @DisplayName("T-MAP-04 a null body fails with the fixed message")
    void nullBody() {
        assertThrows(IllegalStateException.class, () -> mapper.toSummaries(null));
        assertThrows(IllegalStateException.class, () -> mapper.toDetail(null));
    }

    @Test
    @DisplayName("T-MAP-05 list result serialises to exactly the documented JSON, in field order")
    void goldenListJson() throws IOException {
        IssueMapper.IssueList list = mapper.toSummaries(fixture("repo-issues-page.json"));
        PageInfo info = PageInfo.of(PageRequest.of(1, 30), list.issues().size(), false);

        String json = mapper.toJson(new IssuePage(list.issues(), info, "all", list.excludedPullRequests()));

        assertEquals("{\"items\":["
                + "{\"number\":12,\"title\":\"Synthetic issue with two labels\",\"state\":\"open\","
                + "\"author\":\"example-user\",\"labels\":[\"bug\",\"help wanted\"],\"comments\":3,"
                + "\"createdAt\":\"2026-12-01T10:00:00Z\",\"updatedAt\":\"2026-12-14T09:00:00Z\","
                + "\"htmlUrl\":\"https://github.com/example-owner/example-repo/issues/12\"},"
                + "{\"number\":10,\"title\":\"Synthetic closed issue with a string label\",\"state\":\"closed\","
                + "\"author\":\"another-user\",\"labels\":[\"legacy-label\",\"docs\"],\"comments\":0,"
                + "\"createdAt\":\"2026-11-01T08:00:00Z\",\"updatedAt\":\"2026-11-02T08:00:00Z\","
                + "\"htmlUrl\":\"https://github.com/example-owner/example-repo/issues/10\"}],"
                + "\"pagination\":{\"page\":1,\"perPage\":30,\"itemCount\":2,\"hasNextPage\":false},"
                + "\"filter\":{\"state\":\"all\"},\"excludedPullRequests\":2}", json);
    }

    @Test
    @DisplayName("T-MAP-05 an empty page serialises to \"items\": [] with hasNextPage kept")
    void emptyPageJson() {
        PageInfo info = PageInfo.of(PageRequest.of(2, 30), 0, true);

        assertEquals("{\"items\":[],\"pagination\":{\"page\":2,\"perPage\":30,\"itemCount\":0,\"hasNextPage\":true},"
                + "\"filter\":{\"state\":\"open\"},\"excludedPullRequests\":30}",
                mapper.toJson(new IssuePage(List.of(), info, "open", 30)));
    }

    @Test
    @DisplayName("T-MAP-05 detail result serialises to exactly the documented JSON, in field order")
    void goldenDetailJson() throws IOException {
        assertEquals("{\"number\":12,\"title\":\"Synthetic issue with two labels\",\"state\":\"closed\","
                + "\"author\":\"example-user\",\"labels\":[\"bug\",\"help wanted\"],\"comments\":3,"
                + "\"createdAt\":\"2026-12-01T10:00:00Z\",\"updatedAt\":\"2026-12-14T09:00:00Z\","
                + "\"htmlUrl\":\"https://github.com/example-owner/example-repo/issues/12\","
                + "\"stateReason\":\"completed\",\"closedAt\":\"2026-12-14T09:00:00Z\","
                + "\"assignees\":[\"example-user\",\"helper-user\"],\"milestone\":\"Synthetic milestone\","
                + "\"body\":\"Synthetic body.\\nSecond line with \\\"quotes\\\".\"}",
                mapper.toJson(mapper.toDetail(fixture("repo-issue.json"))));
    }

    @Test
    @DisplayName("T-MAP-05 dropped GitHub fields never appear in the results")
    void droppedFieldsAbsent() throws IOException {
        IssueMapper.IssueList list = mapper.toSummaries(fixture("repo-issues-page.json"));
        String listJson = mapper.toJson(new IssuePage(list.issues(), PageInfo.of(PageRequest.of(1, 30), 2, false), "all", 2));
        String detailJson = mapper.toJson(mapper.toDetail(fixture("repo-issue.json")));

        for (String dropped : List.of("node_id", "\"id\"", "api.github.com", "reactions", "author_association",
                "site_admin", "closed_by", "Synthetic pull request", "locked")) {
            assertFalse(listJson.contains(dropped), "list contains " + dropped);
            assertFalse(detailJson.contains(dropped), "detail contains " + dropped);
        }
    }

    @Test
    @DisplayName("T-MAP-05 NFR-01: a full page of 35 issues with 256-character titles and 3 labels stays under 30 KB")
    void fullPageWithinSizeBound() {
        List<IssueSummary> items = new ArrayList<>();
        for (int i = 1; i <= PageRequest.MAX_PER_PAGE; i++) {
            items.add(new IssueSummary(100_000 + i, "t".repeat(256), "closed", "u".repeat(39),
                    List.of("l".repeat(50), "m".repeat(50), "n".repeat(50)), 999,
                    "2026-12-01T10:00:00Z", "2026-12-14T09:00:00Z",
                    "https://github.com/" + "o".repeat(39) + "/" + "r".repeat(100) + "/issues/" + (100_000 + i)));
        }
        PageInfo info = PageInfo.of(PageRequest.of(1, PageRequest.MAX_PER_PAGE), items.size(), true);

        int bytes = mapper.toJson(new IssuePage(items, info, "all", 0)).getBytes(StandardCharsets.UTF_8).length;

        assertTrue(bytes < 30 * 1024, "page size " + bytes + " bytes");
    }

    @Test
    @DisplayName("IssuePage and IssueSummary copy their lists; null lists become empty")
    void recordsCopyLists() {
        List<String> labels = new ArrayList<>(List.of("a"));
        IssueSummary summary = new IssueSummary(1, null, null, null, labels, 0, null, null, null);
        labels.add("b");

        assertEquals(List.of("a"), summary.labels());
        assertEquals(List.of(), new IssueSummary(1, null, null, null, null, 0, null, null, null).labels());
        assertEquals(List.of(), new IssuePage(null, PageInfo.of(PageRequest.of(1, 30), 0, false), "open", 0).items());
    }
}
