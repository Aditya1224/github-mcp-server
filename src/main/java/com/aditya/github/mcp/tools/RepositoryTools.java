package com.aditya.github.mcp.tools;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class RepositoryTools {

    private final HttpClient httpClient;

    public RepositoryTools() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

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
            throw new IllegalArgumentException("GitHub owner is required");
        }

        owner = owner.trim();

        if (!owner.matches("[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?")) {
            throw new IllegalArgumentException("Invalid GitHub owner name");
        }

        try {
            String url = "https://api.github.com/users/"
                    + owner + "/repos?type=public&per_page=100";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "github-mcp-server")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {
                return response.body();
            }

            if (response.statusCode() == 404) {
                throw new IllegalArgumentException(
                        "GitHub owner not found: " + owner);
            }

            throw new IllegalStateException(
                    "GitHub API request failed with HTTP status: "
                            + response.statusCode());

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "GitHub API request interrupted");

        } catch (Exception ex) {
            if (ex instanceof IllegalArgumentException
                    || ex instanceof IllegalStateException) {
                throw (RuntimeException) ex;
            }

            throw new IllegalStateException(
                    "Unable to retrieve GitHub repositories");
        }
    }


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

        try {
            String url = "https://api.github.com/repos/"
                    + owner + "/" + repo;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "github-mcp-server")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {
                return response.body();
            }

            if (response.statusCode() == 404) {
                throw new IllegalArgumentException(
                        "Repository not found");
            }

            throw new IllegalStateException(
                    "GitHub API request failed with HTTP status: "
                            + response.statusCode());

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "GitHub API request interrupted");

        } catch (Exception ex) {
            if (ex instanceof IllegalArgumentException
                    || ex instanceof IllegalStateException) {
                throw (RuntimeException) ex;
            }

            throw new IllegalStateException(
                    "Unable to retrieve GitHub repository");
        }
    }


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

        try {
            String url = "https://api.github.com/repos/"
                    + owner + "/" + repo
                    + "/issues?state=" + state
                    + "&per_page=100";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "github-mcp-server")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {
                return response.body();
            }

            if (response.statusCode() == 404) {
                throw new IllegalArgumentException(
                        "Repository not found");
            }

            throw new IllegalStateException(
                    "GitHub API request failed with HTTP status: "
                            + response.statusCode());

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "GitHub API request interrupted");

        } catch (Exception ex) {
            if (ex instanceof IllegalArgumentException
                    || ex instanceof IllegalStateException) {
                throw (RuntimeException) ex;
            }

            throw new IllegalStateException(
                    "Unable to retrieve GitHub issues");
        }
    }

    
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

        try {
            String url = "https://api.github.com/repos/"
                    + owner + "/" + repo
                    + "/issues/" + issueNumber;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "github-mcp-server")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {
                return response.body();
            }

            if (response.statusCode() == 404) {
                throw new IllegalArgumentException(
                        "Issue or repository not found");
            }

            throw new IllegalStateException(
                    "GitHub API request failed with HTTP status: "
                            + response.statusCode());

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "GitHub API request interrupted");

        } catch (Exception ex) {
            if (ex instanceof IllegalArgumentException
                    || ex instanceof IllegalStateException) {
                throw (RuntimeException) ex;
            }

            throw new IllegalStateException(
                    "Unable to retrieve GitHub issue");
        }
    }


}
