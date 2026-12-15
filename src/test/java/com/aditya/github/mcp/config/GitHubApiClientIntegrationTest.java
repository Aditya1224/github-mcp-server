
package com.aditya.github.mcp.config;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class GitHubApiClientIntegrationTest {

    @Test
    void shouldAuthenticateWithGitHub() {

        String token = System.getenv("GITHUB_TOKEN");

        Assumptions.assumeTrue(
                token != null && !token.isBlank(),
                "GITHUB_TOKEN environment variable is not configured"
        );

        GitHubProperties properties = new GitHubProperties();

        properties.setBaseUrl("https://api.github.com");
        properties.setToken(token);
        properties.setConnectTimeout(Duration.ofSeconds(10));
        properties.setReadTimeout(Duration.ofSeconds(20));

        GitHubApiClient client = new GitHubApiClient(properties);

        String response = client.get("/user");

        assertTrue(
                response.contains("Aditya1224"),
                "Authenticated GitHub user was not found in response"
        );
    }
}
