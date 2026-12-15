
package com.aditya.github.mcp.github;

import java.time.Duration;

import org.hibernate.validator.constraints.time.DurationMax;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * GitHub API settings, checked when Spring binds them at startup (TASK-004, ARCH-06, ARCH-25).
 * Invalid settings stop the server before it accepts any MCP request. The messages are fixed
 * and never contain the token.
 *
 * <p>{@code maxAttempts} and {@code retryBackoff} control the bounded retry of temporary
 * failures (TASK-006): 1 attempt turns retry off.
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

    @Min(value = 1, message = "must be between 1 and 5")
    @Max(value = 5, message = "must be between 1 and 5")
    private int maxAttempts = 3;

    @NotNull(message = "must be set")
    @DurationMin(nanos = 0, message = "must be between 0 and 5 seconds")
    @DurationMax(seconds = 5, message = "must be between 0 and 5 seconds")
    private Duration retryBackoff = Duration.ofMillis(500);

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

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public Duration getRetryBackoff() {
        return retryBackoff;
    }

    public void setRetryBackoff(Duration retryBackoff) {
        this.retryBackoff = retryBackoff;
    }
}
