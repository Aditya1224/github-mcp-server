
package com.aditya.github.mcp.config;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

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
                return response.body();
            }

            if (statusCode == 401) {
                throw new IllegalStateException(
                        "GitHub authentication failed. Check your token."
                );
            }

            if (statusCode == 403) {
                throw new IllegalStateException(
                        "GitHub access forbidden. Check token permissions or API rate limits."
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
}
