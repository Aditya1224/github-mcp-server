package com.aditya.github.mcp.issue;

import java.util.List;

/**
 * Compact view of one GitHub issue, returned by {@code list_issues} instead of GitHub's full
 * issue object (TASK-007 feature SDD §5.2, ARCH-04).
 *
 * @param number    issue number ({@code number})
 * @param title     free text written by a GitHub user; untrusted ({@code title})
 * @param state     {@code open} or {@code closed} ({@code state})
 * @param author    login of the author; untrusted; may be {@code null} ({@code user.login})
 * @param labels    label names; untrusted; never {@code null} ({@code labels[].name})
 * @param comments  number of comments ({@code comments})
 * @param createdAt ISO-8601 UTC timestamp, passed through unchanged ({@code created_at})
 * @param updatedAt ISO-8601 UTC timestamp, passed through unchanged ({@code updated_at})
 * @param htmlUrl   browser URL ({@code html_url})
 */
record IssueSummary(
        int number,
        String title,
        String state,
        String author,
        List<String> labels,
        int comments,
        String createdAt,
        String updatedAt,
        String htmlUrl) {

    IssueSummary {
        labels = labels == null ? List.of() : List.copyOf(labels);
    }
}
