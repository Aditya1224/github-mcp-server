
package com.aditya.github.mcp.tools;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import com.aditya.github.mcp.config.GitHubApiClient;

@Component
public class RepositoryTools {

    private final GitHubApiClient gitHubApiClient;

    public RepositoryTools(GitHubApiClient gitHubApiClient) {
        this.gitHubApiClient = gitHubApiClient;
    }

    // =========================================================
    // 1. LIST REPOSITORIES
    // =========================================================

    @McpTool(
        name = "list_repositories",
        description = "List public GitHub repositories for a GitHub owner"
    )
    public String listRepositories(
            @McpToolParam(
                description = "GitHub username or organization name",
                required = true
            ) String owner) {

        if (owner == null || owner.isBlank()) {
            throw new IllegalArgumentException(
                    "GitHub owner is required");
        }

        owner = owner.trim();

        if (!owner.matches("[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?")) {
            throw new IllegalArgumentException(
                    "Invalid GitHub owner name");
        }

        return gitHubApiClient.get(
                "/users/" + owner + "/repos?type=public&per_page=100"
        );
    }

    // =========================================================
    // 2. GET REPOSITORY DETAILS
    // =========================================================

    @McpTool(
        name = "get_repository",
        description = "Get details of a specific public GitHub repository"
    )
    public String getRepository(
            @McpToolParam(
                description = "GitHub username or organization name",
                required = true
            ) String owner,

            @McpToolParam(
                description = "Repository name",
                required = true
            ) String repo) {

        if (owner == null || owner.isBlank()
                || repo == null || repo.isBlank()) {
            throw new IllegalArgumentException(
                    "Owner and repository name are required");
        }

        owner = owner.trim();
        repo = repo.trim();

        if (!owner.matches("[A-Za-z0-9-]{1,39}")
                || !repo.matches("[A-Za-z0-9._-]{1,100}")) {
            throw new IllegalArgumentException(
                    "Invalid owner or repository name");
        }

        return gitHubApiClient.get(
                "/repos/" + owner + "/" + repo
        );
    }

    // =========================================================
    // 3. LIST ISSUES
    // =========================================================

    @McpTool(
        name = "list_issues",
        description = "List issues from a GitHub repository"
    )
    public String listIssues(
            @McpToolParam(
                description = "GitHub username or organization name",
                required = true
            ) String owner,

            @McpToolParam(
                description = "Repository name",
                required = true
            ) String repo,

            @McpToolParam(
                description = "Issue state: open, closed, or all",
                required = false
            ) String state) {

        if (owner == null || owner.isBlank()
                || repo == null || repo.isBlank()) {
            throw new IllegalArgumentException(
                    "Owner and repository name are required");
        }

        owner = owner.trim();
        repo = repo.trim();

        if (!owner.matches("[A-Za-z0-9-]{1,39}")
                || !repo.matches("[A-Za-z0-9._-]{1,100}")) {
            throw new IllegalArgumentException(
                    "Invalid owner or repository name");
        }

        if (state == null || state.isBlank()) {
            state = "open";
        }

        state = state.trim().toLowerCase();

        if (!state.equals("open")
                && !state.equals("closed")
                && !state.equals("all")) {
            throw new IllegalArgumentException(
                    "State must be open, closed, or all");
        }

        return gitHubApiClient.get(
                "/repos/" + owner + "/" + repo
                        + "/issues?state=" + state + "&per_page=100"
        );
    }

    // =========================================================
    // 4. GET ISSUE DETAILS
    // =========================================================

    @McpTool(
        name = "get_issue",
        description = "Get details of a specific GitHub issue"
    )
    public String getIssue(
            @McpToolParam(
                description = "GitHub username or organization name",
                required = true
            ) String owner,

            @McpToolParam(
                description = "Repository name",
                required = true
            ) String repo,

            @McpToolParam(
                description = "GitHub issue number",
                required = true
            ) int issueNumber) {

        if (owner == null || owner.isBlank()
                || repo == null || repo.isBlank()) {
            throw new IllegalArgumentException(
                    "Owner and repository name are required");
        }

        owner = owner.trim();
        repo = repo.trim();

        if (!owner.matches("[A-Za-z0-9-]{1,39}")
                || !repo.matches("[A-Za-z0-9._-]{1,100}")) {
            throw new IllegalArgumentException(
                    "Invalid owner or repository name");
        }

        if (issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be positive");
        }

        return gitHubApiClient.get(
                "/repos/" + owner + "/" + repo
                        + "/issues/" + issueNumber
        );
    }
}
