package com.aditya.github.mcp.pagination;

/**
 * A validated, client-controlled page request (decision AD-02; TASK-002 feature SDD §8.2, §9.1).
 *
 * <p>Generic: contains nothing specific to repositories, so other list tools can reuse it.
 *
 * @param page    1-based page number, at least {@value #DEFAULT_PAGE}
 * @param perPage page size, from 1 to {@value #MAX_PER_PAGE}
 */
public record PageRequest(int page, int perPage) {

    /** Page used when the client gives none. */
    public static final int DEFAULT_PAGE = 1;

    /** Page size used when the client gives none; GitHub's own default. */
    public static final int DEFAULT_PER_PAGE = 30;

    /**
     * Server-enforced maximum page size. Larger values are rejected, not reduced.
     *
     * <p>Set to 35, below GitHub's own maximum of 100, so that a full page of
     * {@code list_repositories} results stays within 100 KB even in the worst case measured
     * (maximum-length names, 350-character descriptions made of characters that need escaping).
     * Decided by the project owner on 2026-12-15 (TASK-002, replaces "maximum 100" in scope S5).
     *
     * <p>The value is sized for repository summaries. A later list tool with differently sized
     * items (for example {@code list_issues}) should introduce its own maximum rather than reuse
     * this one unchecked.
     */
    public static final int MAX_PER_PAGE = 35;

    static final String PAGE_MESSAGE = "Page must be 1 or greater";
    static final String PER_PAGE_MESSAGE = "perPage must be between 1 and " + MAX_PER_PAGE;

    /**
     * Validates the values. {@code page} is checked before {@code perPage}.
     *
     * @throws IllegalArgumentException with a fixed message that does not repeat the input
     */
    public PageRequest {
        if (page < 1) {
            throw new IllegalArgumentException(PAGE_MESSAGE);
        }
        if (perPage < 1 || perPage > MAX_PER_PAGE) {
            throw new IllegalArgumentException(PER_PAGE_MESSAGE);
        }
    }

    /**
     * Builds a page request from optional tool arguments, applying the defaults for {@code null}.
     *
     * @param page    requested page, or {@code null} for {@value #DEFAULT_PAGE}
     * @param perPage requested page size, or {@code null} for {@value #DEFAULT_PER_PAGE}
     * @throws IllegalArgumentException if a given value is out of range
     */
    public static PageRequest of(Integer page, Integer perPage) {
        return new PageRequest(
                page == null ? DEFAULT_PAGE : page,
                perPage == null ? DEFAULT_PER_PAGE : perPage);
    }
}
