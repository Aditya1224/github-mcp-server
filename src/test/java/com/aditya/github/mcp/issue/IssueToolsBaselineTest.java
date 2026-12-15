package com.aditya.github.mcp.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.net.http.HttpHeaders;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.aditya.github.mcp.github.GitHubApiClient;
import com.aditya.github.mcp.github.GitHubResponse;

/**
 * Baseline regression tests (TASK-002, implementation plan step 1A).
 *
 * <p>These tests record the behaviour of {@code list_issues}, {@code get_repository} and
 * {@code get_issue} as it is before TASK-002 changes any shared code. TASK-002 must not
 * change this behaviour, so these tests must keep passing without modification.
 *
 * <p>Some tests pin known weaknesses on purpose (marked "pins current behaviour" with the
 * review finding). A later task that fixes such a weakness updates the test deliberately.
 *
 * <p>{@code list_repositories} is not covered here: TASK-002 replaces it on purpose.
 */
class IssueToolsBaselineTest {

    // TASK-007: get_issue parses the body, so the stub returns a synthetic issue instead of a marker.
    private static final String RESPONSE = "{\"number\":7,\"title\":\"baseline\",\"state\":\"open\"}";
    private static final String COMPACT_ISSUE = "{\"number\":7,\"title\":\"baseline\",\"state\":\"open\","
            + "\"author\":null,\"labels\":[],\"comments\":0,\"createdAt\":null,\"updatedAt\":null,\"htmlUrl\":null,"
            + "\"stateReason\":null,\"closedAt\":null,\"assignees\":[],\"milestone\":null,\"body\":null}";

    // TASK-007: list_issues reads headers through getResponse and returns a compact page.
    private static final GitHubResponse EMPTY_LIST =
            new GitHubResponse(200, "[]", HttpHeaders.of(Map.of(), (name, value) -> true));
    private static final String EMPTY_OPEN_PAGE = "{\"items\":[],\"pagination\":{\"page\":1,\"perPage\":30,"
            + "\"itemCount\":0,\"hasNextPage\":false},\"filter\":{\"state\":\"open\"},\"excludedPullRequests\":0}";

    private static final String OWNER_39 = "a".repeat(39);
    private static final String OWNER_40 = "a".repeat(40);
    private static final String REPO_100 = "r".repeat(100);
    private static final String REPO_101 = "r".repeat(101);

    private static final String MSG_REQUIRED = "Owner and repository name are required";
    private static final String MSG_INVALID = "Invalid owner or repository name";
    private static final String MSG_STATE = "State must be open, closed, or all";
    private static final String MSG_ISSUE_NUMBER = "Issue number must be positive";

    private GitHubApiClient client;
    private IssueTools tools;

    @BeforeEach
    void setUp() {
        client = mock(GitHubApiClient.class);
        when(client.get(anyString())).thenReturn(RESPONSE);
        when(client.getResponse(anyString())).thenReturn(EMPTY_LIST);
        tools = new IssueTools(client);
    }

    private void assertSingleCall(String expectedEndpoint) {
        verify(client).get(expectedEndpoint);
        verifyNoMoreInteractions(client);
    }

    private void assertSingleListCall(String expectedEndpoint) {
        verify(client).getResponse(expectedEndpoint);
        verifyNoMoreInteractions(client);
    }

    // =========================================================
    // list_issues
    // =========================================================

    @Nested
    @DisplayName("list_issues baseline")
    class ListIssues {

        @Test
        @DisplayName("B-LI-01 null state defaults to open, per_page=30 and page=1, compact result (TASK-007)")
        void nullStateDefaultsToOpen() {
            String result = tools.listIssues("o", "r", null, null, null);

            assertEquals(EMPTY_OPEN_PAGE, result);
            assertSingleListCall("/repos/o/r/issues?state=open&per_page=30&page=1");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        @DisplayName("B-LI-02 empty or blank state defaults to open")
        void blankStateDefaultsToOpen(String state) {
            tools.listIssues("o", "r", state, null, null);

            assertSingleListCall("/repos/o/r/issues?state=open&per_page=30&page=1");
        }

        @ParameterizedTest
        @ValueSource(strings = {"open", "closed", "all"})
        @DisplayName("B-LI-03 allowed states are sent unchanged")
        void allowedStates(String state) {
            tools.listIssues("o", "r", state, null, null);

            assertSingleListCall("/repos/o/r/issues?state=" + state + "&per_page=30&page=1");
        }

        @Test
        @DisplayName("B-LI-04 state is trimmed and lower-cased with Locale.ROOT (run under a Turkish default locale, TASK-007)")
        void stateTrimmedAndLowerCased() {
            Locale previous = Locale.getDefault();
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            try {
                tools.listIssues("o", "r", " CLOSED ", null, null);
            } finally {
                Locale.setDefault(previous);
            }

            assertSingleListCall("/repos/o/r/issues?state=closed&per_page=30&page=1");
        }

        @ParameterizedTest
        @ValueSource(strings = {"merged", "opened", "OPEN CLOSED"})
        @DisplayName("B-LI-05 other states are rejected before any GitHub call")
        void invalidStateRejected(String state) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("o", "r", state, null, null));

            assertEquals(MSG_STATE, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-LI-06 owner and repo are trimmed")
        void ownerAndRepoTrimmed() {
            tools.listIssues(" o ", " r ", null, null, null);

            assertSingleListCall("/repos/o/r/issues?state=open&per_page=30&page=1");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("B-LI-07a missing owner is rejected")
        void missingOwnerRejected(String owner) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues(owner, "r", null, null, null));

            assertEquals(MSG_REQUIRED, ex.getMessage());
            verifyNoInteractions(client);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("B-LI-07b missing repo is rejected")
        void missingRepoRejected(String repo) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("o", repo, null, null, null));

            assertEquals(MSG_REQUIRED, ex.getMessage());
            verifyNoInteractions(client);
        }

        @ParameterizedTest
        @CsvSource({
            "a/b, r",
            "o, r?x",
            "o, r/x",
            "o, ../x"
        })
        @DisplayName("B-LI-08a owner or repo with disallowed characters is rejected")
        void disallowedCharactersRejected(String owner, String repo) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues(owner, repo, null, null, null));

            assertEquals(MSG_INVALID, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-LI-08b owner of 40 characters and repo of 101 characters are rejected")
        void tooLongRejected() {
            assertEquals(MSG_INVALID, assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues(OWNER_40, "r", null, null, null)).getMessage());
            assertEquals(MSG_INVALID, assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("o", REPO_101, null, null, null)).getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-LI-09 boundary lengths and allowed repo characters are accepted")
        void boundariesAccepted() {
            tools.listIssues(OWNER_39, REPO_100, null, null, null);
            tools.listIssues("o", "my.repo_name-1", null, null, null);

            verify(client).getResponse("/repos/" + OWNER_39 + "/" + REPO_100 + "/issues?state=open&per_page=30&page=1");
            verify(client).getResponse("/repos/o/my.repo_name-1/issues?state=open&per_page=30&page=1");
            verifyNoMoreInteractions(client);
        }

        @Test
        @DisplayName("B-LI-10 owner '-bad-' is accepted (pins current behaviour, ARCH-10)")
        void lenientOwnerRuleAccepted() {
            tools.listIssues("-bad-", "r", null, null, null);

            assertSingleListCall("/repos/-bad-/r/issues?state=open&per_page=30&page=1");
        }

        @Test
        @DisplayName("B-LI-11 owner and repo are checked before state")
        void ownerCheckedBeforeState() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("a/b", "r", "merged", null, null));

            assertEquals(MSG_INVALID, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-LI-12 client exceptions propagate unchanged")
        void clientExceptionPropagates() {
            IllegalStateException failure =
                    new IllegalStateException("GitHub API rate limit exceeded. Wait at least 60 seconds before retrying.");
            when(client.getResponse(anyString())).thenThrow(failure);

            IllegalStateException thrown = assertThrows(IllegalStateException.class,
                    () -> tools.listIssues("o", "r", null, null, null));

            assertSame(failure, thrown);
        }
    }

    // =========================================================
    // get_issue
    // =========================================================

    @Nested
    @DisplayName("get_issue baseline")
    class GetIssue {

        @Test
        @DisplayName("B-GI-01 endpoint /repos/{owner}/{repo}/issues/{n}, compact result (TASK-007)")
        void endpointAndPassThrough() {
            String result = tools.getIssue("o", "r", 7);

            assertEquals(COMPACT_ISSUE, result);
            assertSingleCall("/repos/o/r/issues/7");
        }

        @ParameterizedTest
        @ValueSource(ints = {1, Integer.MAX_VALUE})
        @DisplayName("B-GI-02 positive issue numbers are accepted unchanged")
        void positiveNumbersAccepted(int issueNumber) {
            tools.getIssue("o", "r", issueNumber);

            assertSingleCall("/repos/o/r/issues/" + issueNumber);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
        @DisplayName("B-GI-03 zero and negative issue numbers are rejected")
        void nonPositiveNumbersRejected(int issueNumber) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.getIssue("o", "r", issueNumber));

            assertEquals(MSG_ISSUE_NUMBER, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-GI-04 owner and repo are trimmed")
        void ownerAndRepoTrimmed() {
            tools.getIssue(" o ", " r ", 7);

            assertSingleCall("/repos/o/r/issues/7");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("B-GI-05a missing owner is rejected")
        void missingOwnerRejected(String owner) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.getIssue(owner, "r", 7));

            assertEquals(MSG_REQUIRED, ex.getMessage());
            verifyNoInteractions(client);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("B-GI-05b missing repo is rejected")
        void missingRepoRejected(String repo) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.getIssue("o", repo, 7));

            assertEquals(MSG_REQUIRED, ex.getMessage());
            verifyNoInteractions(client);
        }

        @ParameterizedTest
        @CsvSource({
            "a/b, r",
            "o, r?x"
        })
        @DisplayName("B-GI-06a owner or repo with disallowed characters is rejected")
        void disallowedCharactersRejected(String owner, String repo) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.getIssue(owner, repo, 7));

            assertEquals(MSG_INVALID, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-GI-06b owner of 40 characters and repo of 101 characters are rejected")
        void tooLongRejected() {
            assertEquals(MSG_INVALID, assertThrows(IllegalArgumentException.class,
                    () -> tools.getIssue(OWNER_40, "r", 7)).getMessage());
            assertEquals(MSG_INVALID, assertThrows(IllegalArgumentException.class,
                    () -> tools.getIssue("o", REPO_101, 7)).getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-GI-07 owner '-bad-' is accepted (pins current behaviour, ARCH-10)")
        void lenientOwnerRuleAccepted() {
            tools.getIssue("-bad-", "r", 7);

            assertSingleCall("/repos/-bad-/r/issues/7");
        }

        @Test
        @DisplayName("B-GI-08 owner and repo are checked before the issue number")
        void ownerCheckedBeforeIssueNumber() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.getIssue("a/b", "r", 0));

            assertEquals(MSG_INVALID, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-GI-09 client exceptions propagate unchanged")
        void clientExceptionPropagates() {
            IllegalStateException failure =
                    new IllegalStateException("GitHub authentication failed. Check your token.");
            when(client.get(anyString())).thenThrow(failure);

            IllegalStateException thrown = assertThrows(IllegalStateException.class,
                    () -> tools.getIssue("o", "r", 7));

            assertSame(failure, thrown);
        }
    }
}
