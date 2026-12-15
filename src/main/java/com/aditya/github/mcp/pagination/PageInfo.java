package com.aditya.github.mcp.pagination;

/**
 * Pagination metadata returned with every page of a list tool
 * (decision AD-02; TASK-002 feature SDD §6.1).
 *
 * <p>There is deliberately no total count: GitHub's list endpoints do not return one, and
 * computing it would need extra requests.
 *
 * @param page        the page returned, after defaults
 * @param perPage     the page size used, after defaults
 * @param itemCount   number of items on this page
 * @param hasNextPage {@code true} if GitHub reported a next page ({@code Link: rel="next"})
 */
public record PageInfo(int page, int perPage, int itemCount, boolean hasNextPage) {

    /**
     * Builds the metadata for one page.
     *
     * @param request     the validated request that produced the page
     * @param itemCount   number of items on the page
     * @param hasNextPage whether GitHub reported a next page
     */
    public static PageInfo of(PageRequest request, int itemCount, boolean hasNextPage) {
        return new PageInfo(request.page(), request.perPage(), itemCount, hasNextPage);
    }
}
