package com.aditya.github.mcp.issue;

import java.util.List;
import java.util.Objects;

import com.aditya.github.mcp.pagination.PageInfo;

/**
 * One page of {@code list_issues} results (TASK-007 feature SDD §5.2).
 *
 * @param items                issues on this page, pull requests removed; never {@code null}
 * @param pagination           page metadata; {@code itemCount} counts issues only
 * @param state                the state filter applied, after defaults
 * @param excludedPullRequests pull requests GitHub returned on this page and the server removed
 */
record IssuePage(List<IssueSummary> items, PageInfo pagination, String state, int excludedPullRequests) {

    IssuePage {
        items = items == null ? List.of() : List.copyOf(items);
        Objects.requireNonNull(pagination, "pagination");
        Objects.requireNonNull(state, "state");
    }
}
