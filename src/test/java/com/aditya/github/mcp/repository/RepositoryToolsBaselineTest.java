package com.aditya.github.mcp.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;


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

    // TASK-008: get_repository parses the body, so the stub returns a synthetic repository instead of a marker.
    private static final String RESPONSE = "{\"name\":\"r\",\"full_name\":\"o/r\",\"visibility\":\"public\"}";
    private static final String COMPACT_REPOSITORY = "{\"name\":\"r\",\"fullName\":\"o/r\",\"description\":null,"
            + "\"visibility\":\"public\",\"htmlUrl\":null,\"defaultBranch\":null,\"openIssuesCount\":0,\"updatedAt\":null,"
            + "\"owner\":null,\"language\":null,\"topics\":[],\"homepage\":null,\"license\":null,\"fork\":false,"
            + "\"archived\":false,\"stargazersCount\":0,\"forksCount\":0,\"createdAt\":null,\"pushedAt\":null}";

    private static final String OWNER_39 = "a".repeat(39);
    private static final String OWNER_40 = "a".repeat(40);
    private static final String REPO_100 = "r".repeat(100);
    private static final String REPO_101 = "r".repeat(101);

    private static final String MSG_REQUIRED = "Owner and repository name are required";
    private static final String MSG_INVALID = "Invalid owner or repository name";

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
    // get_repository
    // =========================================================

    @Nested
    @DisplayName("get_repository baseline")
    class GetRepository {

        @Test
        @DisplayName("B-GR-01 endpoint /repos/{owner}/{repo}, compact result (TASK-008)")
        void endpointAndPassThrough() {
            String result = tools.getRepository("o", "r");

            assertEquals(COMPACT_REPOSITORY, result);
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

}
