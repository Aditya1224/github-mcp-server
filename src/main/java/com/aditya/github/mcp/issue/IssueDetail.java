package com.aditya.github.mcp.issue;

import java.util.List;

/**
 * One GitHub issue as returned by {@code get_issue} (TASK-007 feature SDD §5.3, ARCH-04): the
 * {@link IssueSummary} fields plus the fields a reader of one issue needs.
 *
 * @param summary     the nine summary fields
 * @param stateReason {@code completed}, {@code not_planned}, {@code reopened} or {@code null} ({@code state_reason})
 * @param closedAt    ISO-8601 UTC timestamp or {@code null} ({@code closed_at})
 * @param assignees   assignee logins; untrusted; never {@code null} ({@code assignees[].login})
 * @param milestone   milestone title; untrusted; may be {@code null} ({@code milestone.title})
 * @param body        full issue text written by a GitHub user; untrusted; may be {@code null} ({@code body})
 */
record IssueDetail(
        IssueSummary summary,
        String stateReason,
        String closedAt,
        List<String> assignees,
        String milestone,
        String body) {

    IssueDetail {
        assignees = assignees == null ? List.of() : List.copyOf(assignees);
    }
}
