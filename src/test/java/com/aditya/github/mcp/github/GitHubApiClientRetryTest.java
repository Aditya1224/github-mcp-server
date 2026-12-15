package com.aditya.github.mcp.github;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.sun.net.httpserver.HttpServer;

/**
 * Bounded retry of temporary failures in {@link GitHubApiClient} (TASK-006 feature SDD §6.1,
 * T-RETRY-01 to T-RETRY-06). The stub answers with a scripted list of statuses and repeats
 * the last one; waits are a few milliseconds.
 */
class GitHubApiClientRetryTest {

    private static final String TOKEN = "ghp_TASK006_retry_token_never_printed";

    private HttpServer server;
    private final AtomicInteger requests = new AtomicInteger();
    private final CountDownLatch firstRequest = new CountDownLatch(1);
    private volatile List<Integer> script = List.of(200);
    private volatile long delayMillis;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            int index = requests.getAndIncrement();
            firstRequest.countDown();
            if (delayMillis > 0) {
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
            int status = script.get(Math.min(index, script.size() - 1));
            byte[] body = ("{\"attempt\":" + (index + 1) + "}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
        Thread.interrupted();
    }

    private GitHubApiClient client(String baseUrl, int maxAttempts, Duration backoff, Duration readTimeout) {
        GitHubProperties properties = new GitHubProperties();
        properties.setBaseUrl(baseUrl);
        properties.setToken(TOKEN);
        properties.setConnectTimeout(Duration.ofSeconds(5));
        properties.setReadTimeout(readTimeout);
        properties.setMaxAttempts(maxAttempts);
        properties.setRetryBackoff(backoff);
        return new GitHubApiClient(properties);
    }

    private GitHubApiClient client(int maxAttempts) {
        return client("http://localhost:" + server.getAddress().getPort(), maxAttempts,
                Duration.ofMillis(2), Duration.ofSeconds(5));
    }

    @ParameterizedTest(name = "{0} then 200")
    @ValueSource(ints = {502, 503, 504})
    @DisplayName("T-RETRY-01 a temporary 502, 503 or 504 followed by 200 returns the result")
    void temporaryFailureThenSuccess(int status) {
        script = List.of(status, 200);

        assertEquals("{\"attempt\":2}", client(3).get("/x"));
        assertEquals(2, requests.get());
    }

    @Test
    @DisplayName("T-RETRY-01 two temporary failures then 200 within 3 attempts")
    void twoFailuresThenSuccess() {
        script = List.of(503, 502, 200);

        assertEquals("{\"attempt\":3}", client(3).getResponse("/x").body());
        assertEquals(3, requests.get());
    }

    @ParameterizedTest(name = "max-attempts {0}")
    @CsvSource({"1", "3", "5"})
    @DisplayName("T-RETRY-02 retries stop at max-attempts with the existing message")
    void stopsAtMaxAttempts(int maxAttempts) {
        script = List.of(503);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> client(maxAttempts).get("/x"));

        assertEquals("GitHub API request failed. HTTP status: 503", ex.getMessage());
        assertEquals(maxAttempts, requests.get());
        assertFalse(ex.getMessage().contains(TOKEN));
    }

    @Test
    @DisplayName("T-RETRY-02 the last status decides the message: 503 then 404 gives not found")
    void lastStatusIsMapped() {
        script = List.of(503, 404);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> client(3).get("/x"));

        assertEquals("GitHub resource not found.", ex.getMessage());
        assertEquals(2, requests.get());
    }

    @Test
    @DisplayName("T-RETRY-02 a rate limit after a 503 is reported, not retried")
    void rateLimitAfterTemporaryFailureIsNotRetried() {
        script = List.of(503, 429);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> client(5).get("/x"));

        assertTrue(ex.getMessage().startsWith("GitHub API rate limit exceeded."));
        assertEquals(2, requests.get());
    }

    @Test
    @DisplayName("T-RETRY-03 a refused connection is retried and ends with the existing message")
    void refusedConnectionIsRetried() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        GitHubApiClient client = client("http://127.0.0.1:" + closedPort, 3,
                Duration.ofMillis(200), Duration.ofSeconds(5));

        long start = System.nanoTime();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> client.get("/x"));
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        assertEquals("Unable to communicate with GitHub API.", ex.getMessage());
        assertTrue(ex.getCause() instanceof ConnectException, "cause: " + ex.getCause());
        // Two waits of at least 100 ms and 200 ms prove three attempts were made.
        assertTrue(elapsedMillis >= 300, "elapsed " + elapsedMillis + " ms");
    }

    @Test
    @DisplayName("T-RETRY-03 connection failures are retryable; read timeouts and other I/O errors are not")
    void retryableExceptions() {
        assertTrue(GitHubApiClient.isRetryable(new ConnectException("refused")));
        assertTrue(GitHubApiClient.isRetryable(new HttpConnectTimeoutException("connect timed out")));
        assertFalse(GitHubApiClient.isRetryable(new HttpTimeoutException("request timed out")));
        assertFalse(GitHubApiClient.isRetryable(new IOException("connection reset")));
    }

    @Test
    @DisplayName("T-RETRY-03 only 502, 503 and 504 are retryable statuses")
    void retryableStatuses() {
        for (int status = 100; status < 600; status++) {
            boolean expected = status == 502 || status == 503 || status == 504;
            assertEquals(expected, GitHubApiClient.isRetryable(status), "status " + status);
        }
    }

    @Test
    @DisplayName("T-RETRY-04 a read timeout is not retried")
    void readTimeoutIsNotRetried() {
        delayMillis = 1_000;
        GitHubApiClient client = client("http://localhost:" + server.getAddress().getPort(), 3,
                Duration.ofMillis(2), Duration.ofMillis(200));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> client.get("/x"));

        assertEquals("Unable to communicate with GitHub API.", ex.getMessage());
        assertTrue(ex.getCause() instanceof HttpTimeoutException, "cause: " + ex.getCause());
        assertEquals(1, requests.get());
    }

    @Test
    @DisplayName("T-RETRY-05 each wait lies between half and all of the capped, doubled backoff")
    void backoffBounds() {
        long base = 500;
        long[][] limits = {{250, 500}, {500, 1000}, {1000, 2000}, {1000, 2000}};
        for (int attempt = 1; attempt <= 4; attempt++) {
            long low = GitHubApiClient.backoffMillis(base, attempt, 0.0);
            long high = GitHubApiClient.backoffMillis(base, attempt, 0.999_999);
            assertEquals(limits[attempt - 1][0], low, "lowest wait, attempt " + attempt);
            assertEquals(limits[attempt - 1][1], high, "highest wait, attempt " + attempt);
        }
        assertEquals(0, GitHubApiClient.backoffMillis(0, 1, 0.5));
    }

    @Test
    @DisplayName("T-RETRY-05 defaults add at most 1.5 s of waiting to a failing call")
    void defaultWaitBudget() {
        long total = GitHubApiClient.backoffMillis(500, 1, 0.999_999)
                + GitHubApiClient.backoffMillis(500, 2, 0.999_999);
        assertEquals(1_500, total);
    }

    @Test
    @DisplayName("T-RETRY-06 an interrupt during the wait stops retrying and keeps the interrupt flag")
    void interruptDuringWait() throws InterruptedException {
        script = List.of(503);
        GitHubApiClient client = client("http://localhost:" + server.getAddress().getPort(), 3,
                Duration.ofSeconds(5), Duration.ofSeconds(5));
        Thread caller = Thread.currentThread();
        Thread interrupter = new Thread(() -> {
            try {
                firstRequest.await(5, TimeUnit.SECONDS);
                Thread.sleep(200);
            } catch (InterruptedException ex) {
                return;
            }
            caller.interrupt();
        });
        interrupter.start();

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> client.get("/x"));

        assertEquals("GitHub API request interrupted.", ex.getMessage());
        assertTrue(Thread.interrupted(), "interrupt flag must be kept");
        assertEquals(1, requests.get());
        interrupter.join();
    }
}
