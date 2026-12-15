package com.aditya.github.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Starts the server as a separate process and talks MCP to it over STDIO, the way a client does
 * (TASK-004 feature SDD §14: T-STDIO-01, T-STDIO-02, T-LOG-01).
 *
 * <p>The child process uses only the production {@code application.yml} (RF-3), a synthetic token
 * and a temporary log folder. It makes no GitHub request: the only tool call fails the framework's
 * schema check before any project code runs.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class StdioProtocolChannelTest {

    private static final long REPLY_TIMEOUT_MS = 60_000;

    @TempDir
    static Path tempDir;

    private Process process;
    private final List<String> stdout = new CopyOnWriteArrayList<>();
    private final List<String> stderr = new CopyOnWriteArrayList<>();
    private Path logDir;
    private Path workDir;

    @BeforeAll
    @Timeout(120)
    void startServerAndExchangeMessages() throws Exception {
        logDir = Files.createDirectories(tempDir.resolve("logs"));
        workDir = Files.createDirectories(tempDir.resolve("work"));

        ProcessBuilder builder = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"),
                GitHubMcpServerApplication.class.getName(),
                "--spring.config.location=classpath:/application.yml")
                .directory(workDir.toFile());
        builder.environment().put("GITHUB_TOKEN", "test-token");
        builder.environment().put("GITHUB_MCP_LOG_DIR", logDir.toString());
        process = builder.start();

        collect(process.getInputStream(), stdout);
        collect(process.getErrorStream(), stderr);

        OutputStream stdin = process.getOutputStream();
        send(stdin, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":"
                + "{\"protocolVersion\":\"2025-06-18\",\"capabilities\":{},"
                + "\"clientInfo\":{\"name\":\"stdio-test\",\"version\":\"1\"}}}");
        awaitReply(1);
        send(stdin, "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");
        send(stdin, "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}");
        awaitReply(2);
        // Rejected by the schema check (no GitHub call); the framework logs a WARN line for it,
        // which before TASK-004 appeared on stdout between two responses.
        send(stdin, "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":"
                + "{\"name\":\"get_issue\",\"arguments\":{\"owner\":\"o\",\"repo\":\"r\",\"issueNumber\":\"abc\"}}}");
        awaitReply(3);
    }

    @AfterAll
    void stopServer() throws InterruptedException {
        if (process != null) {
            process.destroy();
            if (!process.waitFor(10, TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
        }
    }

    @Test
    @DisplayName("T-STDIO-01 every stdout line is a JSON-RPC 2.0 message")
    void stdoutCarriesOnlyJsonRpc() {
        assertFalse(stdout.isEmpty());
        for (String line : stdout) {
            if (line.isBlank()) {
                continue;
            }
            JsonNode message;
            try {
                message = JsonMapper.shared().readTree(line);
            } catch (RuntimeException e) {
                fail("stdout line is not JSON: " + abbreviate(line));
                return;
            }
            assertEquals("2.0", message.path("jsonrpc").asString(), "not JSON-RPC 2.0: " + abbreviate(line));
        }
    }

    @Test
    @DisplayName("T-STDIO-01 the server answers initialize, tools/list and a rejected tools/call")
    void serverAnswers() {
        assertNotNull(reply(1).path("result").get("protocolVersion"));
        assertEquals(4, reply(2).path("result").path("tools").size());
        assertTrue(reply(3).path("result").path("isError").booleanValue());
    }

    @Test
    @DisplayName("T-STDIO-02 log lines are written to stderr instead")
    void logsGoToStderr() {
        String err = String.join("\n", stderr);
        assertTrue(err.contains("Started GitHubMcpServerApplication"), "startup log line missing from stderr");
        assertTrue(err.contains("get_issue"), "tool input warning missing from stderr");
    }

    @Test
    @DisplayName("T-LOG-01 the log file is written to GITHUB_MCP_LOG_DIR, not the working directory")
    void logFileLocation() throws IOException {
        Path logFile = logDir.resolve("github-mcp-server.log");
        assertTrue(Files.isRegularFile(logFile), "log file missing in GITHUB_MCP_LOG_DIR");
        assertTrue(Files.readString(logFile, StandardCharsets.UTF_8).contains("Started GitHubMcpServerApplication"));
        try (var entries = Files.list(workDir)) {
            assertEquals(0, entries.count(), "files were created in the working directory");
        }
    }

    private void send(OutputStream stdin, String json) throws IOException {
        stdin.write((json + "\n").getBytes(StandardCharsets.UTF_8));
        stdin.flush();
    }

    private void awaitReply(int id) throws InterruptedException {
        long deadline = System.currentTimeMillis() + REPLY_TIMEOUT_MS;
        while (System.currentTimeMillis() < deadline) {
            if (findReply(id) != null) {
                return;
            }
            if (!process.isAlive()) {
                fail("server exited before replying to id " + id + "; stderr:\n" + String.join("\n", stderr));
            }
            Thread.sleep(100);
        }
        fail("no reply to id " + id + " within " + REPLY_TIMEOUT_MS + " ms");
    }

    private JsonNode reply(int id) {
        JsonNode reply = findReply(id);
        assertNotNull(reply, "no reply to id " + id);
        return reply;
    }

    private JsonNode findReply(int id) {
        for (String line : stdout) {
            try {
                JsonNode message = JsonMapper.shared().readTree(line);
                if (message.path("id").asInt(-1) == id) {
                    return message;
                }
            } catch (RuntimeException ignored) {
                // Not JSON; T-STDIO-01 reports it.
            }
        }
        return null;
    }

    private static void collect(InputStream stream, List<String> target) {
        Thread reader = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    target.add(line);
                }
            } catch (IOException ignored) {
                // Stream closed when the process ends.
            }
        });
        reader.setDaemon(true);
        reader.start();
    }

    private static String abbreviate(String line) {
        return line.length() <= 200 ? line : line.substring(0, 200) + "...";
    }
}
