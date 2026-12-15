package com.aditya.github.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.aditya.github.mcp.github.GitHubApiClient;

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
class RepositoryToolsBaselineTest {

    private static final String RESPONSE = "{\"marker\":\"baseline\"}";

    private static final String OWNER_39 = "a".repeat(39);
    private static final String OWNER_40 = "a".repeat(40);
    private static final String REPO_100 = "r".repeat(100);
    private static final String REPO_101 = "r".repeat(101);

    private static final String MSG_REQUIRED = "Owner and repository name are required";
    private static final String MSG_INVALID = "Invalid owner or repository name";
    private static final String MSG_STATE = "State must be open, closed, or all";
    private static final String MSG_ISSUE_NUMBER = "Issue number must be positive";

    private GitHubApiClient client;
    private RepositoryTools tools;

    @BeforeEach
    void setUp() {
        client = mock(GitHubApiClient.class);
        when(client.get(anyString())).thenReturn(RESPONSE);
        tools = new RepositoryTools(client);
    }

    private void assertSingleCall(String expectedEndpoint) {
        verify(client).get(expectedEndpoint);
        verifyNoMoreInteractions(client);
    }

    // =========================================================
    // list_issues
    // =========================================================

    @Nested
    @DisplayName("list_issues baseline")
    class ListIssues {

        @Test
        @DisplayName("B-LI-01 null state defaults to open, per_page=100, response passed through")
        void nullStateDefaultsToOpen() {
            String result = tools.listIssues("o", "r", null);

            assertEquals(RESPONSE, result);
            assertSingleCall("/repos/o/r/issues?state=open&per_page=100");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        @DisplayName("B-LI-02 empty or blank state defaults to open")
        void blankStateDefaultsToOpen(String state) {
            tools.listIssues("o", "r", state);

            assertSingleCall("/repos/o/r/issues?state=open&per_page=100");
        }

        @ParameterizedTest
        @ValueSource(strings = {"open", "closed", "all"})
        @DisplayName("B-LI-03 allowed states are sent unchanged")
        void allowedStates(String state) {
            tools.listIssues("o", "r", state);

            assertSingleCall("/repos/o/r/issues?state=" + state + "&per_page=100");
        }

        @Test
        @DisplayName("B-LI-04 state is trimmed and lower-cased (run under Locale.ROOT)")
        void stateTrimmedAndLowerCased() {
            Locale previous = Locale.getDefault();
            Locale.setDefault(Locale.ROOT);
            try {
                tools.listIssues("o", "r", " CLOSED ");
            } finally {
                Locale.setDefault(previous);
            }

            assertSingleCall("/repos/o/r/issues?state=closed&per_page=100");
        }

        @ParameterizedTest
        @ValueSource(strings = {"merged", "opened", "OPEN CLOSED"})
        @DisplayName("B-LI-05 other states are rejected before any GitHub call")
        void invalidStateRejected(String state) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("o", "r", state));

            assertEquals(MSG_STATE, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-LI-06 owner and repo are trimmed")
        void ownerAndRepoTrimmed() {
            tools.listIssues(" o ", " r ", null);

            assertSingleCall("/repos/o/r/issues?state=open&per_page=100");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("B-LI-07a missing owner is rejected")
        void missingOwnerRejected(String owner) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues(owner, "r", null));

            assertEquals(MSG_REQUIRED, ex.getMessage());
            verifyNoInteractions(client);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("B-LI-07b missing repo is rejected")
        void missingRepoRejected(String repo) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("o", repo, null));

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
                    () -> tools.listIssues(owner, repo, null));

            assertEquals(MSG_INVALID, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-LI-08b owner of 40 characters and repo of 101 characters are rejected")
        void tooLongRejected() {
            assertEquals(MSG_INVALID, assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues(OWNER_40, "r", null)).getMessage());
            assertEquals(MSG_INVALID, assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("o", REPO_101, null)).getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-LI-09 boundary lengths and allowed repo characters are accepted")
        void boundariesAccepted() {
            tools.listIssues(OWNER_39, REPO_100, null);
            tools.listIssues("o", "my.repo_name-1", null);

            verify(client).get("/repos/" + OWNER_39 + "/" + REPO_100 + "/issues?state=open&per_page=100");
            verify(client).get("/repos/o/my.repo_name-1/issues?state=open&per_page=100");
            verifyNoMoreInteractions(client);
        }

        @Test
        @DisplayName("B-LI-10 owner '-bad-' is accepted (pins current behaviour, ARCH-10)")
        void lenientOwnerRuleAccepted() {
            tools.listIssues("-bad-", "r", null);

            assertSingleCall("/repos/-bad-/r/issues?state=open&per_page=100");
        }

        @Test
        @DisplayName("B-LI-11 owner and repo are checked before state")
        void ownerCheckedBeforeState() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.listIssues("a/b", "r", "merged"));

            assertEquals(MSG_INVALID, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-LI-12 client exceptions propagate unchanged")
        void clientExceptionPropagates() {
            IllegalStateException failure =
                    new IllegalStateException("GitHub API rate limit exceeded. Wait at least 60 seconds before retrying.");
            when(client.get(anyString())).thenThrow(failure);

            IllegalStateException thrown = assertThrows(IllegalStateException.class,
                    () -> tools.listIssues("o", "r", null));

            assertSame(failure, thrown);
        }
    }

    // =========================================================
    // get_repository
    // =========================================================

    @Nested
    @DisplayName("get_repository baseline")
    class GetRepository {

        @Test
        @DisplayName("B-GR-01 endpoint /repos/{owner}/{repo}, response passed through")
        void endpointAndPassThrough() {
            String result = tools.getRepository("o", "r");

            assertEquals(RESPONSE, result);
            assertSingleCall("/repos/o/r");
        }

        @Test
        @DisplayName("B-GR-02 owner and repo are trimmed")
        void ownerAndRepoTrimmed() {
            tools.getRepository(" o ", " r ");

            assertSingleCall("/repos/o/r");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("B-GR-03a missing owner is rejected")
        void missingOwnerRejected(String owner) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.getRepository(owner, "r"));

            assertEquals(MSG_REQUIRED, ex.getMessage());
            verifyNoInteractions(client);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("B-GR-03b missing repo is rejected")
        void missingRepoRejected(String repo) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.getRepository("o", repo));

            assertEquals(MSG_REQUIRED, ex.getMessage());
            verifyNoInteractions(client);
        }

        @ParameterizedTest
        @CsvSource({
            "a/b, r",
            "o, r?x",
            "o, ../x"
        })
        @DisplayName("B-GR-04a owner or repo with disallowed characters is rejected")
        void disallowedCharactersRejected(String owner, String repo) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tools.getRepository(owner, repo));

            assertEquals(MSG_INVALID, ex.getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-GR-04b owner of 40 characters and repo of 101 characters are rejected")
        void tooLongRejected() {
            assertEquals(MSG_INVALID, assertThrows(IllegalArgumentException.class,
                    () -> tools.getRepository(OWNER_40, "r")).getMessage());
            assertEquals(MSG_INVALID, assertThrows(IllegalArgumentException.class,
                    () -> tools.getRepository("o", REPO_101)).getMessage());
            verifyNoInteractions(client);
        }

        @Test
        @DisplayName("B-GR-05 boundary lengths and allowed repo characters are accepted")
        void boundariesAccepted() {
            tools.getRepository(OWNER_39, REPO_100);
            tools.getRepository("o", "my.repo_name-1");

            verify(client).get("/repos/" + OWNER_39 + "/" + REPO_100);
            verify(client).get("/repos/o/my.repo_name-1");
            verifyNoMoreInteractions(client);
        }

        @Test
        @DisplayName("B-GR-06 owner '-bad-' is accepted (pins current behaviour, ARCH-10)")
        void lenientOwnerRuleAccepted() {
            tools.getRepository("-bad-", "r");

            assertSingleCall("/repos/-bad-/r");
        }

        @Test
        @DisplayName("B-GR-07 client exceptions propagate unchanged")
        void clientExceptionPropagates() {
            IllegalArgumentException failure = new IllegalArgumentException("GitHub resource not found.");
            when(client.get(anyString())).thenThrow(failure);

            IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                    () -> tools.getRepository("o", "r"));

            assertSame(failure, thrown);
        }

        @Test
        @DisplayName("B-GR-08 repo '..' is accepted (pins current behaviour; dot-only names, see plan step 1A)")
        void dotOnlyRepoAccepted() {
            tools.getRepository("o", "..");

            assertSingleCall("/repos/o/..");
        }
    }

    // =========================================================
    // get_issue
    // =========================================================

    @Nested
    @DisplayName("get_issue baseline")
    class GetIssue {

        @Test
        @DisplayName("B-GI-01 endpoint /repos/{owner}/{repo}/issues/{n}, response passed through")
        void endpointAndPassThrough() {
            String result = tools.getIssue("o", "r", 7);

            assertEquals(RESPONSE, result);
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
