package com.aditya.github.mcp.repository;

import java.util.Locale;

/**
 * The visibility filter of {@code list_repositories} (TASK-002 feature SDD §5.2, §9.1).
 *
 * <p>Each value maps to GitHub's {@code visibility} query parameter of {@code GET /user/repos}.
 */
public enum RepositoryVisibility {

    PUBLIC("public"),
    PRIVATE("private"),
    ALL("all");

    static final String INVALID_MESSAGE = "Visibility must be public, private, or all";

    private final String apiValue;

    RepositoryVisibility(String apiValue) {
        this.apiValue = apiValue;
    }

    /**
     * Parses the tool argument.
     *
     * <p>{@code null} or blank gives {@link #ALL}. Otherwise surrounding whitespace is removed and
     * the value is compared case-insensitively, using {@link Locale#ROOT} so the result does not
     * depend on the machine's default locale (ARCH-17).
     *
     * @throws IllegalArgumentException with a fixed message that does not repeat the input
     */
    public static RepositoryVisibility parse(String value) {
        if (value == null || value.isBlank()) {
            return ALL;
        }
        String normalized = value.strip().toLowerCase(Locale.ROOT);
        for (RepositoryVisibility visibility : values()) {
            if (visibility.apiValue.equals(normalized)) {
                return visibility;
            }
        }
        throw new IllegalArgumentException(INVALID_MESSAGE);
    }

    /** The value sent to GitHub, and echoed in the tool result's {@code filter.visibility}. */
    public String apiValue() {
        return apiValue;
    }
}
