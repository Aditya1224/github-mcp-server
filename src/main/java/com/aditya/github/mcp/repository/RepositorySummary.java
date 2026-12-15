package com.aditya.github.mcp.repository;

/**
 * Compact view of one GitHub repository, returned by {@code list_repositories}
 * instead of GitHub's full repository object (TASK-002 feature SDD §6.2, ARCH-04).
 *
 * <p>Only these fields are ever returned. Every other GitHub field, including the
 * {@code owner} object, {@code permissions} and all {@code *_url} templates, is dropped.
 *
 * @param name            repository name ({@code name})
 * @param fullName        {@code owner/name} ({@code full_name})
 * @param description     free text written by the repository owner; untrusted; may be {@code null}
 * @param visibility      {@code public} or {@code private}, as GitHub sends it ({@code visibility})
 * @param htmlUrl         browser URL ({@code html_url})
 * @param defaultBranch   default branch name ({@code default_branch})
 * @param openIssuesCount open issues, including open pull requests, as GitHub counts them ({@code open_issues_count})
 * @param updatedAt       ISO-8601 UTC timestamp, passed through unchanged ({@code updated_at})
 */
public record RepositorySummary(
        String name,
        String fullName,
        String description,
        String visibility,
        String htmlUrl,
        String defaultBranch,
        int openIssuesCount,
        String updatedAt) {
}
