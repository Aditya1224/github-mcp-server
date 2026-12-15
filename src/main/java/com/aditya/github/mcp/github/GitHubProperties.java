
package com.aditya.github.mcp.github;

import java.time.Duration;

import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * GitHub API settings, checked when Spring binds them at startup (TASK-004, ARCH-06, ARCH-25).
 * Invalid settings stop the server before it accepts any MCP request. The messages are fixed
 * and never contain the token.
 */
@Validated
@ConfigurationProperties(prefix = "github.api")
public class GitHubProperties {

    @NotBlank(message = "must be set")
    @Pattern(regexp = "^https://\\S+$", message = "must start with https://")
    private String baseUrl;

    @NotBlank(message = "must be set (GITHUB_TOKEN)")
    private String token;

    @NotNull(message = "must be set")
    @DurationMin(nanos = 1, message = "must be positive")
    private Duration connectTimeout = Duration.ofSeconds(10);

    @NotNull(message = "must be set")
    @DurationMin(nanos = 1, message = "must be positive")
    private Duration readTimeout = Duration.ofSeconds(20);

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
    }
}
