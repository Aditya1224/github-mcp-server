package com.aditya.github.mcp.github;

import java.net.http.HttpHeaders;

/**
 * A successful GitHub API response: status code, body and <strong>response</strong> headers
 * (TASK-002 feature SDD §7.4, ARCH-03).
 *
 * <p>Gives callers access to headers such as {@code Link}, which is needed for pagination.
 * It never contains request headers, so the {@code Authorization} token is not part of it.
 *
 * @param statusCode HTTP status code; currently always 200, the only status
 *                   {@link GitHubApiClient} treats as success
 * @param body       response body
 * @param headers    response headers as received from GitHub
 */
public record GitHubResponse(int statusCode, String body, HttpHeaders headers) {
}
