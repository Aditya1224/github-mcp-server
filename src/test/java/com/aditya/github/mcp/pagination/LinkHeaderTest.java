package com.aditya.github.mcp.pagination;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpHeaders;
import java.util.Arrays;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests for {@link LinkHeader#hasNext(HttpHeaders)}
 * (TASK-002 feature SDD §8.4, §14.1, T-LINK-01 to T-LINK-06).
 */
class LinkHeaderTest {

    private static final String GITHUB_FIRST_PAGE =
            "<https://api.github.com/user/repos?page=2&per_page=30>; rel=\"next\", "
            + "<https://api.github.com/user/repos?page=4&per_page=30>; rel=\"last\"";

    private static final String GITHUB_LAST_PAGE =
            "<https://api.github.com/user/repos?page=1&per_page=30>; rel=\"first\", "
            + "<https://api.github.com/user/repos?page=3&per_page=30>; rel=\"prev\"";

    private static HttpHeaders headers(String name, String... values) {
        return HttpHeaders.of(Map.of(name, Arrays.asList(values)), (n, v) -> true);
    }

    private static HttpHeaders link(String... values) {
        return headers("Link", values);
    }

    @Test
    @DisplayName("T-LINK-01 no headers, or no Link header, means no next page")
    void noHeader() {
        assertFalse(LinkHeader.hasNext(null));
        assertFalse(LinkHeader.hasNext(HttpHeaders.of(Map.of(), (n, v) -> true)));
        assertFalse(LinkHeader.hasNext(headers("X-RateLimit-Remaining", "4999")));
    }

    @Test
    @DisplayName("T-LINK-02 GitHub's first-page header with rel=\"next\" means a next page exists")
    void githubNext() {
        assertTrue(LinkHeader.hasNext(link(GITHUB_FIRST_PAGE)));
        assertTrue(LinkHeader.hasNext(link("<https://api.github.com/user/repos?page=2>; rel=\"next\"")));
    }

    @Test
    @DisplayName("T-LINK-02b header name is case-insensitive")
    void headerNameCaseInsensitive() {
        assertTrue(LinkHeader.hasNext(headers("link", GITHUB_FIRST_PAGE)));
        assertTrue(LinkHeader.hasNext(headers("LINK", GITHUB_FIRST_PAGE)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        GITHUB_LAST_PAGE,
        "<https://api.github.com/user/repos?page=4>; rel=\"last\"",
        "<https://api.github.com/user/repos?page=2>; rel=\"nextish\"",
        "<https://api.github.com/user/repos?page=2>; rel=\"prev-next\"",
        "<https://api.github.com/user/repos?page=2>; title=\"next\""
    })
    @DisplayName("T-LINK-03 only prev, first or last, or 'next' outside the rel relation, means no next page")
    void noNextRelation(String value) {
        assertFalse(LinkHeader.hasNext(link(value)));
    }

    @Test
    @DisplayName("T-LINK-04 several Link header values are all read")
    void severalHeaderValues() {
        assertTrue(LinkHeader.hasNext(link(
                "<https://api.github.com/user/repos?page=1>; rel=\"first\"",
                "<https://api.github.com/user/repos?page=3>; rel=\"next\"")));
        assertFalse(LinkHeader.hasNext(link(
                "<https://api.github.com/user/repos?page=1>; rel=\"first\"",
                "<https://api.github.com/user/repos?page=3>; rel=\"prev\"")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "<https://api.github.com/user/repos?page=2>; rel=next",
        "<https://api.github.com/user/repos?page=2>; REL=\"NEXT\"",
        "<https://api.github.com/user/repos?page=2> ;  rel = \" next \" ",
        "<https://api.github.com/user/repos?page=2>; rel=\"next last\"",
        "<https://api.github.com/user/repos?page=2>; type=\"text/html\"; rel=\"next\"",
        "<https://api.github.com/user/repos?page=1>; rel=\"prev\",<https://api.github.com/user/repos?page=3>; rel=\"next\""
    })
    @DisplayName("T-LINK-05 unquoted, upper-case, spaced and multi-relation forms are recognised")
    void lenientForms(String value) {
        assertTrue(LinkHeader.hasNext(link(value)));
    }

    @Test
    @DisplayName("T-LINK-05b text inside the URL is never interpreted")
    void urlContentIgnored() {
        assertFalse(LinkHeader.hasNext(link(
                "<https://api.github.com/user/repos?a=1,rel=next;rel=\"next\"&page=4>; rel=\"last\"")));
        assertTrue(LinkHeader.hasNext(link(
                "<https://api.github.com/user/repos?affiliation=owner,collaborator&page=2>; rel=\"next\"")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "   ",
        "garbage",
        ",,,;;;",
        "<",
        ">",
        "<https://api.github.com/user/repos?page=2",
        "rel=\"next\"",
        "; rel=\"next\"",
        "<>; rel",
        "<>; rel=",
        "<https://api.github.com/user/repos?page=2>; rel=\"next",
        "<https://api.github.com/user/repos?page=2>; rel=\"\"",
        "<https://api.github.com/user/repos?page=2>; rel=\""
    })
    @DisplayName("T-LINK-06 malformed values give false and never throw")
    void malformedValues(String value) {
        assertDoesNotThrow(() -> LinkHeader.hasNext(link(value)));
        assertFalse(LinkHeader.hasNext(link(value)));
    }

    @Test
    @DisplayName("T-LINK-06b a malformed entry does not hide a valid next entry in another header value")
    void malformedAndValidTogether() {
        assertTrue(LinkHeader.hasNext(link("garbage", "<https://api.github.com/user/repos?page=2>; rel=\"next\"")));
    }
}
