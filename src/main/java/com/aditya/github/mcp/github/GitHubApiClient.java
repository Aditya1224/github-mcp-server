
package com.aditya.github.mcp.github;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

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

    /**
     * Sends one GET request and maps the result. Temporary failures (HTTP 502, 503, 504, a
     * refused connection or a connect timeout) are retried up to {@code max-attempts} in
     * total, with a growing, jittered wait (TASK-006). When the attempts run out, the error is
     * the same as for a single failed attempt.
     */
    public GitHubResponse getResponse(String endpoint) {

        int maxAttempts = properties.getMaxAttempts();

        for (int attempt = 1; ; attempt++) {

            boolean lastAttempt = attempt >= maxAttempts;

            try {
                HttpResponse<String> response = send(endpoint);

                if (lastAttempt || !isRetryable(response.statusCode())) {
                    return toResult(response);
                }

            } catch (InterruptedException ex) {

                Thread.currentThread().interrupt();

                throw new IllegalStateException(
                        "GitHub API request interrupted.", ex
                );

            } catch (IOException ex) {

                if (lastAttempt || !isRetryable(ex)) {
                    throw new IllegalStateException(
                            "Unable to communicate with GitHub API.", ex
                    );
                }
            }

            pause(attempt);
        }
    }

    private HttpResponse<String> send(String endpoint)
            throws IOException, InterruptedException {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(properties.getBaseUrl() + endpoint))
                .timeout(properties.getReadTimeout())
                .header("Accept", "application/vnd.github+json")
                .header("Authorization", "Bearer " + properties.getToken())
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "github-mcp-server")
                .GET()
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    /** The existing status mapping, unchanged by TASK-006. */
    private GitHubResponse toResult(HttpResponse<String> response) {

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
    }

    /** 502, 503 and 504 mean "temporarily unavailable"; nothing else is retried (OQ-01). */
    static boolean isRetryable(int statusCode) {
        return statusCode == 502 || statusCode == 503 || statusCode == 504;
    }

    /**
     * Only connection failures are retried. {@code HttpConnectTimeoutException} is a subclass
     * of {@code HttpTimeoutException}, so it is checked first; a read timeout is not retried
     * (OQ-02, RF-1).
     */
    static boolean isRetryable(IOException ex) {
        return ex instanceof ConnectException || ex instanceof HttpConnectTimeoutException;
    }

    private void pause(int attempt) {

        long millis = backoffMillis(
                properties.getRetryBackoff().toMillis(),
                attempt,
                ThreadLocalRandom.current().nextDouble());

        if (millis <= 0) {
            return;
        }

        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "GitHub API request interrupted.", ex
            );
        }
    }

    /**
     * Wait before retry number {@code attempt} (1 = after the first attempt): a value between
     * half and all of {@code min(base * 2^(attempt - 1), 4 * base)}, chosen by
     * {@code random} in [0, 1).
     */
    static long backoffMillis(long baseMillis, int attempt, double random) {

        if (baseMillis <= 0) {
            return 0;
        }

        long ceiling = Math.min(baseMillis << Math.min(attempt - 1, 2), 4 * baseMillis);
        long half = ceiling / 2;

        return half + Math.round(random * (ceiling - half));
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

            message += retryAfterText(retryAfter.trim());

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

    /**
     * Text for a {@code Retry-After} value (TASK-006, ARCH-24): whole seconds or an HTTP date.
     * Anything else gives the default wait. The raw header value is never copied into the text.
     */
    static String retryAfterText(String value) {

        if (value.matches("\\d{1,9}")) {
            return "Retry after " + Long.parseLong(value) + " seconds.";
        }

        try {
            Instant instant = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
            return "Retry after " + instant + " UTC.";
        } catch (DateTimeParseException ex) {
            return "Wait at least 60 seconds before retrying.";
        }
    }
}
