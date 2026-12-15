package com.aditya.github.mcp.repository;

import java.util.List;
import java.util.Objects;

/**
 * Compact view of one GitHub repository, returned by {@code get_repository} instead of
 * GitHub's full repository object (TASK-008 feature SDD §5.2, ARCH-04).
 *
 * <p>The eight {@code list_repositories} fields, plus the fields below. Every other GitHub
 * field, including {@code permissions}, the {@code owner} object, {@code parent}, {@code source}
 * and all {@code *_url} fields except {@code html_url}, is dropped.
 *
 * @param summary         the eight fields shared with {@code list_repositories}
 * @param owner           owner login ({@code owner.login})
 * @param language        main language as GitHub detects it; may be {@code null}
 * @param topics          topics; untrusted text
 * @param homepage        homepage URL written by the owner; untrusted; may be {@code null}
 * @param license         SPDX identifier ({@code license.spdx_id}); {@code null} without a license
 * @param fork            whether the repository is a fork
 * @param archived        whether the repository is archived
 * @param stargazersCount stars ({@code stargazers_count})
 * @param forksCount      forks ({@code forks_count})
 * @param createdAt       ISO-8601 UTC timestamp, passed through ({@code created_at})
 * @param pushedAt        ISO-8601 UTC timestamp of the last push, passed through ({@code pushed_at})
 */
record RepositoryDetail(
        RepositorySummary summary,
        String owner,
        String language,
        List<String> topics,
        String homepage,
        String license,
        boolean fork,
        boolean archived,
        int stargazersCount,
        int forksCount,
        String createdAt,
        String pushedAt) {

    RepositoryDetail {
        Objects.requireNonNull(summary, "summary");
        topics = topics == null ? List.of() : List.copyOf(topics);
    }
}
