package com.aditya.github.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Checks the package rules of the TASK-005 feature SDD §11.3 on every build (T-ARCH-01).
 *
 * <p>Reads the source files under {@code src/main/java} with plain JDK code (OQ-01: no
 * ArchUnit). A project package named in a non-comment line of a file, in an {@code import}
 * or as a fully qualified name, counts as a dependency.
 *
 * <p>A new feature package must be added to {@link #ALLOWED}; an unknown package fails.
 */
class PackageDependencyTest {

    private static final Path SOURCES = Path.of("src", "main", "java", "com", "aditya", "github", "mcp");

    /** Project packages each package may use; "" is the root package. */
    private static final Map<String, Set<String>> ALLOWED = Map.of(
            "", Set.of(),
            "github", Set.of(),
            "pagination", Set.of(),
            "repository", Set.of("github", "pagination"),
            "issue", Set.of("github", "pagination"));

    private static final Pattern PROJECT_REFERENCE =
            Pattern.compile("\\bcom\\.aditya\\.github\\.mcp\\.([a-z][a-z0-9_]*)\\b");

    private static List<Path> files;

    @BeforeAll
    static void readSources() throws IOException {
        try (Stream<Path> stream = Files.walk(SOURCES)) {
            files = stream.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
    }

    @Test
    @DisplayName("T-ARCH-01: every production package is a known package")
    void everyPackageIsKnown() {
        Set<String> found = new TreeSet<>();
        files.forEach(file -> found.add(packageOf(file)));
        assertEquals(new TreeSet<>(ALLOWED.keySet()), found,
                "production packages differ from the rule table in TASK-005 SDD §11.3");
    }

    @Test
    @DisplayName("T-ARCH-01: no package uses a project package it is not allowed to")
    void dependenciesFollowRules() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : files) {
            String own = packageOf(file);
            Set<String> allowed = ALLOWED.getOrDefault(own, Set.of());
            for (String line : codeLines(file)) {
                if (line.startsWith("package ")) {
                    continue;
                }
                Matcher m = PROJECT_REFERENCE.matcher(line);
                while (m.find()) {
                    String used = m.group(1);
                    if (!used.equals(own) && !allowed.contains(used)) {
                        violations.add(SOURCES.relativize(file) + ": uses " + used);
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), "package rule violations: " + violations);
    }

    @Test
    @DisplayName("T-ARCH-01: production code never writes to System.out or System.err")
    void noConsoleOutput() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : files) {
            for (String line : codeLines(file)) {
                if (line.contains("System.out") || line.contains("System.err")) {
                    violations.add(SOURCES.relativize(file).toString());
                }
            }
        }
        assertTrue(violations.isEmpty(), "console output in: " + violations);
    }

    private static String packageOf(Path file) {
        Path dir = SOURCES.relativize(file).getParent();
        return dir == null ? "" : dir.toString().replace('\\', '.').replace('/', '.');
    }

    /** Lines of the file without comments, trimmed. */
    private static List<String> codeLines(Path file) throws IOException {
        List<String> result = new ArrayList<>();
        boolean inBlockComment = false;
        for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String line = raw.strip();
            if (inBlockComment) {
                int end = line.indexOf("*/");
                if (end < 0) {
                    continue;
                }
                inBlockComment = false;
                line = line.substring(end + 2).strip();
            }
            int start = line.indexOf("/*");
            if (start >= 0 && line.indexOf("*/", start + 2) < 0) {
                inBlockComment = true;
                line = line.substring(0, start).strip();
            }
            int lineComment = line.indexOf("//");
            if (lineComment >= 0) {
                line = line.substring(0, lineComment).strip();
            }
            if (!line.isEmpty()) {
                result.add(line);
            }
        }
        return result;
    }
}
