
package com.aditya.github.mcp.github;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Locale;

import org.springframework.stereotype.Component;

@Component
public class GitHubApiClient {

    private final GitHubProperties properties;
    private final HttpClient httpClient;

    public GitHubApiClient(GitHubProperties properties) {

        this.properties = properties;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
    }

    public String get(String endpoint) {
        return getResponse(endpoint).body();
    }

    public GitHubResponse getResponse(String endpoint) {

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getBaseUrl() + endpoint))
                    .timeout(properties.getReadTimeout())
                    .header("Accept", "application/vnd.github+json")
                    .header("Authorization", "Bearer " + properties.getToken())
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "github-mcp-server")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            int statusCode = response.statusCode();

            if (statusCode == 200) {
                return new GitHubResponse(statusCode, response.body(), response.headers());
            }

            if (statusCode == 401) {
                throw new IllegalStateException(
                        "GitHub authentication failed. Check your token."
                );
            }

            if (statusCode == 403 || statusCode == 429) {

                if (isRateLimitExceeded(response)) {
                    throw createRateLimitException(response);
                }

                throw new IllegalStateException(
                        "GitHub access forbidden. Check token permissions."
                );
            }

            if (statusCode == 404) {
                throw new IllegalArgumentException(
                        "GitHub resource not found."
                );
            }

            throw new IllegalStateException(
                    "GitHub API request failed. HTTP status: " + statusCode
            );

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "GitHub API request interrupted.", ex
            );

        } catch (IOException ex) {

            throw new IllegalStateException(
                    "Unable to communicate with GitHub API.", ex
            );
        }
    }

    private boolean isRateLimitExceeded(HttpResponse<String> response) {

        String remaining = response.headers()
                .firstValue("X-RateLimit-Remaining")
                .orElse("");

        String retryAfter = response.headers()
                .firstValue("Retry-After")
                .orElse("");

        String responseBody = response.body() == null
                ? ""
                : response.body().toLowerCase(Locale.ROOT);

        return response.statusCode() == 429
                || "0".equals(remaining)
                || !retryAfter.isBlank()
                || responseBody.contains("secondary rate limit")
                || responseBody.contains("abuse detection");
    }

    private IllegalStateException createRateLimitException(
            HttpResponse<String> response) {

        String retryAfter = response.headers()
                .firstValue("Retry-After")
                .orElse("");

        String remaining = response.headers()
                .firstValue("X-RateLimit-Remaining")
                .orElse("");

        String reset = response.headers()
                .firstValue("X-RateLimit-Reset")
                .orElse("");

        String message = "GitHub API rate limit exceeded. ";

        if (!retryAfter.isBlank()) {

            message += "Retry after " + retryAfter + " seconds.";

        } else if ("0".equals(remaining) && !reset.isBlank()) {

            try {
                message += "Retry after "
                        + Instant.ofEpochSecond(Long.parseLong(reset))
                        + " UTC.";
            } catch (NumberFormatException ex) {
                message += "Wait before retrying. Reset header is invalid.";
            }

        } else {

            message += "Wait at least 60 seconds before retrying.";
        }

        return new IllegalStateException(message);
    }
}
