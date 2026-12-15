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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * Startup validation of {@code github.api.*} as Spring binds it (TASK-004 feature SDD §14:
 * T-CFG-01 to T-CFG-05).
 */
class GitHubPropertiesValidationTest {

    private static final String SECRET = "ghp_TASK004_secret_value_never_printed";

    private static final String[] VALID = {
            "github.api.base-url=https://api.github.com",
            "github.api.token=" + SECRET,
            "github.api.connect-timeout=10s",
            "github.api.read-timeout=20s"
    };

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(GitHubProperties.class)
    static class Config {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class)
            .withPropertyValues(VALID);

    @Test
    @DisplayName("valid settings start and bind as configured")
    void validSettingsBind() {
        runner.run(context -> {
            assertNull(context.getStartupFailure());
            GitHubProperties properties = context.getBean(GitHubProperties.class);
            assertEquals("https://api.github.com", properties.getBaseUrl());
            assertEquals(SECRET, properties.getToken());
            assertEquals(Duration.ofSeconds(10), properties.getConnectTimeout());
            assertEquals(Duration.ofSeconds(20), properties.getReadTimeout());
        });
    }

    @ParameterizedTest(name = "token [{0}]")
    @ValueSource(strings = {"", "   "})
    @DisplayName("T-CFG-01 an empty or blank token stops startup")
    void blankTokenFails(String token) {
        assertFailsOn("github.api.token", "must be set (GITHUB_TOKEN)", "github.api.token=" + token);
    }

    @Test
    @DisplayName("T-CFG-01 a missing token stops startup")
    void missingTokenFails() {
        new ApplicationContextRunner()
                .withUserConfiguration(Config.class)
                .withPropertyValues("github.api.base-url=https://api.github.com")
                .run(context -> assertFailure(context.getStartupFailure(),
                        "github.api.token", "must be set (GITHUB_TOKEN)"));
    }

    @Test
    @DisplayName("T-CFG-02 an undefined environment variable behind ${VAR:} stops startup")
    void undefinedVariableFails() {
        assertFailsOn("github.api.token", "must be set (GITHUB_TOKEN)",
                "github.api.token=${TASK004_VARIABLE_THAT_IS_NEVER_DEFINED:}");
    }

    @Test
    @DisplayName("T-CFG-02 application.yml binds the token as ${GITHUB_TOKEN:}")
    void applicationYmlUsesEmptyDefault() throws IOException {
        try (InputStream in = GitHubProperties.class.getResourceAsStream("/application.yml")) {
            assertNotNull(in);
            String yml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(yml.contains("token: ${GITHUB_TOKEN:}"));
        }
    }

    @ParameterizedTest(name = "base-url [{0}]")
    @ValueSource(strings = {"http://api.github.com", "ftp://api.github.com", "api.github.com", "https://", "https://api.github.com/ x"})
    @DisplayName("T-CFG-03 a base URL that is not https:// stops startup")
    void nonHttpsBaseUrlFails(String baseUrl) {
        assertFailsOn("github.api.base-url", "must start with https://", "github.api.base-url=" + baseUrl);
    }

    @Test
    @DisplayName("T-CFG-03 an empty base URL stops startup")
    void emptyBaseUrlFails() {
        assertFailsOn("github.api.base-url", "must be set", "github.api.base-url=");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"github.api.connect-timeout=0s", "github.api.connect-timeout=-1s",
            "github.api.read-timeout=0s", "github.api.read-timeout=-5s"})
    @DisplayName("T-CFG-04 a zero or negative timeout stops startup")
    void nonPositiveTimeoutFails(String setting) {
        String property = setting.substring(0, setting.indexOf('='));
        assertFailsOn(property, "must be positive", setting);
    }

    @Test
    @DisplayName("T-CFG-05 no failure message contains the token")
    void tokenNeverInFailure() {
        runner.withPropertyValues("github.api.base-url=http://api.github.com", "github.api.read-timeout=0s")
                .run(context -> {
                    Throwable failure = context.getStartupFailure();
                    assertNotNull(failure);
                    for (String text : texts(failure)) {
                        assertFalse(text.contains(SECRET), "token found in: " + text);
                    }
                });
    }

    private void assertFailsOn(String property, String message, String... settings) {
        runner.withPropertyValues(settings)
                .run(context -> assertFailure(context.getStartupFailure(), property, message));
    }

    private static void assertFailure(Throwable failure, String property, String message) {
        assertNotNull(failure, "startup should fail");
        String all = String.join("\n", texts(failure));
        assertTrue(all.contains(property), "property not named: " + all);
        assertTrue(all.contains(message), "message missing: " + all);
        assertFalse(all.contains(SECRET), "token found in failure");
    }

    private static List<String> texts(Throwable failure) {
        List<String> texts = new ArrayList<>();
        for (Throwable t = failure; t != null; t = t.getCause()) {
            texts.add(String.valueOf(t));
        }
        return texts;
    }
}
