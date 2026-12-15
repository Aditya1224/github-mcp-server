package com.aditya.github.mcp.pagination;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests for {@link PageRequest} and {@link PageInfo}
 * (TASK-002 feature SDD §14.1, T-PAGE-01 to T-PAGE-07).
 */
class PageRequestTest {

    private static final String PAGE_MESSAGE = "Page must be 1 or greater";
    private static final String PER_PAGE_MESSAGE = "perPage must be between 1 and 35";

    @Test
    @DisplayName("constants: default page 1, default perPage 30, maximum 35 (owner decision 2026-12-15)")
    void constants() {
        assertEquals(1, PageRequest.DEFAULT_PAGE);
        assertEquals(30, PageRequest.DEFAULT_PER_PAGE);
        assertEquals(35, PageRequest.MAX_PER_PAGE);
    }

    @Test
    @DisplayName("T-PAGE-01 null page and null perPage give page 1, perPage 30")
    void defaults() {
        assertEquals(new PageRequest(1, 30), PageRequest.of(null, null));
        assertEquals(new PageRequest(1, 20), PageRequest.of(null, 20));
        assertEquals(new PageRequest(7, 30), PageRequest.of(7, null));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 1000, Integer.MAX_VALUE})
    @DisplayName("T-PAGE-02 any page of 1 or greater is accepted unchanged")
    void validPages(int page) {
        assertEquals(page, PageRequest.of(page, null).page());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    @DisplayName("T-PAGE-03 page below 1 is rejected with the fixed message")
    void invalidPages(int page) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> PageRequest.of(page, null));
        assertEquals(PAGE_MESSAGE, ex.getMessage());
    }

    @Test
    @DisplayName("T-PAGE-04 null perPage gives the default 30")
    void defaultPerPage() {
        assertEquals(30, PageRequest.of(1, null).perPage());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 30, 34, 35})
    @DisplayName("T-PAGE-05 perPage from 1 to 35 is accepted unchanged")
    void validPerPage(int perPage) {
        assertEquals(perPage, PageRequest.of(null, perPage).perPage());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 36, 50, 100, 101, 1000, Integer.MAX_VALUE, Integer.MIN_VALUE})
    @DisplayName("T-PAGE-06 perPage outside 1..35 is rejected, not reduced (OQ-01)")
    void invalidPerPage(int perPage) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> PageRequest.of(null, perPage));
        assertEquals(PER_PAGE_MESSAGE, ex.getMessage());
    }

    @Test
    @DisplayName("T-PAGE-07 messages are fixed text, page is checked before perPage, and the constructor validates too")
    void messagesOrderAndConstructor() {
        assertEquals(PAGE_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> PageRequest.of(0, 500)).getMessage());
        assertEquals(PER_PAGE_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> new PageRequest(1, 36)).getMessage());
        assertEquals(PAGE_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> new PageRequest(0, 30)).getMessage());
    }

    @Test
    @DisplayName("PageInfo.of copies the effective page and perPage from the request")
    void pageInfoFromRequest() {
        PageInfo info = PageInfo.of(PageRequest.of(3, null), 12, true);

        assertEquals(new PageInfo(3, 30, 12, true), info);
    }
}
