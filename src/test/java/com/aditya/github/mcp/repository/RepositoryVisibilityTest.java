package com.aditya.github.mcp.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests for {@link RepositoryVisibility} (TASK-002 feature SDD §14.1, T-VIS-01 to T-VIS-04).
 */
class RepositoryVisibilityTest {

    private static final String MESSAGE = "Visibility must be public, private, or all";

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", " "})
    @DisplayName("T-VIS-01 null, empty or blank gives ALL")
    void blankGivesAll(String value) {
        assertEquals(RepositoryVisibility.ALL, RepositoryVisibility.parse(value));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "public|PUBLIC",
        "private|PRIVATE",
        "all|ALL",
        "PUBLIC|PUBLIC",
        "' PRIVATE '|PRIVATE",
        "All|ALL",
        "'\tpublic\n'|PUBLIC"
    })
    @DisplayName("T-VIS-02 allowed values are accepted in any letter case, surrounding whitespace removed")
    void allowedValues(String value, RepositoryVisibility expected) {
        assertEquals(expected, RepositoryVisibility.parse(value));
    }

    @ParameterizedTest
    @ValueSource(strings = {"internal", "x", "publicx", "pub lic", "public,private", "owner", "ALL;"})
    @DisplayName("T-VIS-03 anything else is rejected with the fixed message")
    void otherValuesRejected(String value) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> RepositoryVisibility.parse(value));

        assertEquals(MESSAGE, ex.getMessage());
    }

    @Test
    @DisplayName("T-VIS-04 parsing does not depend on the default locale (Turkish dotless i, ARCH-17)")
    void independentOfDefaultLocale() {
        Locale previous = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            assertEquals(RepositoryVisibility.PRIVATE, RepositoryVisibility.parse("PRIVATE"));
            assertEquals(RepositoryVisibility.PUBLIC, RepositoryVisibility.parse("PUBLIC"));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    @DisplayName("apiValue is the lower-case value sent to GitHub")
    void apiValues() {
        assertEquals("public", RepositoryVisibility.PUBLIC.apiValue());
        assertEquals("private", RepositoryVisibility.PRIVATE.apiValue());
        assertEquals("all", RepositoryVisibility.ALL.apiValue());
    }
}
