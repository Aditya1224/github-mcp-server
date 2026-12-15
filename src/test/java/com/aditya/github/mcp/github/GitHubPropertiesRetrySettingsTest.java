package com.aditya.github.mcp.github;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * Startup validation of the retry settings {@code github.api.max-attempts} and
 * {@code github.api.retry-backoff} (TASK-006 feature SDD §8, T-CFG-01).
 */
class GitHubPropertiesRetrySettingsTest {

    private static final String SECRET = "ghp_TASK006_secret_value_never_printed";

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(GitHubProperties.class)
    static class Config {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class)
            .withPropertyValues(
                    "github.api.base-url=https://api.github.com",
                    "github.api.token=" + SECRET);

    @Test
    @DisplayName("T-CFG-01 without settings the defaults are 3 attempts and 500 ms")
    void defaults() {
        runner.run(context -> {
            assertNull(context.getStartupFailure());
            GitHubProperties properties = context.getBean(GitHubProperties.class);
            assertEquals(3, properties.getMaxAttempts());
            assertEquals(Duration.ofMillis(500), properties.getRetryBackoff());
        });
    }

    @ParameterizedTest(name = "max-attempts={0}, retry-backoff={1}")
    @CsvSource({"1, 0ms", "5, 5s", "2, 250ms"})
    @DisplayName("T-CFG-01 values at and inside the limits bind")
    void validValuesBind(int attempts, String backoff) {
        runner.withPropertyValues("github.api.max-attempts=" + attempts, "github.api.retry-backoff=" + backoff)
                .run(context -> {
                    assertNull(context.getStartupFailure());
                    assertEquals(attempts, context.getBean(GitHubProperties.class).getMaxAttempts());
                });
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "github.api.max-attempts=0, github.api.max-attempts, must be between 1 and 5",
            "github.api.max-attempts=6, github.api.max-attempts, must be between 1 and 5",
            "github.api.max-attempts=-1, github.api.max-attempts, must be between 1 and 5",
            "github.api.retry-backoff=-1ms, github.api.retry-backoff, must be between 0 and 5 seconds",
            "github.api.retry-backoff=6s, github.api.retry-backoff, must be between 0 and 5 seconds",
            "github.api.retry-backoff=5001ms, github.api.retry-backoff, must be between 0 and 5 seconds"})
    @DisplayName("T-CFG-01 values outside the limits stop startup with a fixed message")
    void invalidValuesFail(String setting, String property, String message) {
        runner.withPropertyValues(setting).run(context -> {
            Throwable failure = context.getStartupFailure();
            assertNotNull(failure, "startup should fail");
            String all = String.join("\n", texts(failure));
            assertTrue(all.contains(property), "property not named: " + all);
            assertTrue(all.contains(message), "message missing: " + all);
            assertFalse(all.contains(SECRET), "token found in failure");
        });
    }

    @Test
    @DisplayName("T-CFG-01 application.yml sets max-attempts 3 and retry-backoff 500ms")
    void applicationYmlSetsRetry() throws IOException {
        try (InputStream in = GitHubProperties.class.getResourceAsStream("/application.yml")) {
            assertNotNull(in);
            String yml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(yml.contains("max-attempts: 3"));
            assertTrue(yml.contains("retry-backoff: 500ms"));
        }
    }

    private static List<String> texts(Throwable failure) {
        List<String> texts = new ArrayList<>();
        for (Throwable t = failure; t != null; t = t.getCause()) {
            texts.add(String.valueOf(t));
        }
        return texts;
    }
}
