package com.aditya.github.mcp.repository;

import java.util.List;
import java.util.Objects;

import com.aditya.github.mcp.pagination.PageInfo;

/**
 * One page of {@code list_repositories} results: the envelope returned to the MCP client
 * (TASK-002 feature SDD §6.1).
 *
 * @param items      repositories on this page; never {@code null} ({@code null} becomes an empty list)
 * @param pagination page metadata, including {@code hasNextPage}
 * @param filter     the filter that was applied, after defaults
 */
public record RepositoryPage(List<RepositorySummary> items, PageInfo pagination, Filter filter) {

    public RepositoryPage {
        items = items == null ? List.of() : List.copyOf(items);
        Objects.requireNonNull(pagination, "pagination");
        Objects.requireNonNull(filter, "filter");
    }

    /**
     * The filter applied to the GitHub request.
     *
     * @param visibility  {@code public}, {@code private} or {@code all}
     * @param affiliation always {@code owner} for {@code list_repositories}: only repositories
     *                    the authenticated user owns are listed
     */
    public record Filter(String visibility, String affiliation) {
    }
}
