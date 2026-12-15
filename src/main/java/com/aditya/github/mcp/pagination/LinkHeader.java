package com.aditya.github.mcp.pagination;

import java.net.http.HttpHeaders;

/**
 * Reads GitHub's {@code Link} response header (TASK-002 feature SDD §8.4).
 *
 * <p>Example: {@code <https://api.github.com/user/repos?page=2>; rel="next", <...?page=4>; rel="last"}.
 *
 * <p>Rules:
 * <ul>
 *   <li>All values of the header are read; header names are case-insensitive.</li>
 *   <li>Text inside {@code <...>} is a URL and is never interpreted, so a URL that happens to
 *       contain {@code ,} or {@code rel=next} cannot change the result.</li>
 *   <li>{@code rel} may be quoted or unquoted, in any letter case, and may list several
 *       relations separated by spaces.</li>
 *   <li>Only the presence of {@code next} matters. URLs are never returned or followed.</li>
 *   <li>A missing or malformed header gives {@code false}; this class never throws.</li>
 * </ul>
 */
public final class LinkHeader {

    private LinkHeader() {
    }

    /**
     * @param headers response headers; may be {@code null}
     * @return {@code true} if any {@code Link} entry has the relation {@code next}
     */
    public static boolean hasNext(HttpHeaders headers) {
        if (headers == null) {
            return false;
        }
        for (String value : headers.allValues("link")) {
            if (value != null && containsNext(value)) {
                return true;
            }
        }
        return false;
    }

    /** Scans one header value entry by entry: {@code <url>; param; param, <url>; param ...}. */
    static boolean containsNext(String value) {
        int index = 0;
        int length = value.length();

        while (index < length) {
            int open = value.indexOf('<', index);
            if (open < 0) {
                return false;
            }
            int close = value.indexOf('>', open + 1);
            if (close < 0) {
                return false;
            }
            int end = endOfEntry(value, close + 1);
            if (relationIncludesNext(value.substring(close + 1, end))) {
                return true;
            }
            index = end + 1;
        }
        return false;
    }

    /** Index of the next {@code ,} outside double quotes, or the end of the value. */
    private static int endOfEntry(String value, int from) {
        boolean quoted = false;
        for (int i = from; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (c == ',' && !quoted) {
                return i;
            }
        }
        return value.length();
    }

    /** Looks for a {@code rel} parameter whose relations include {@code next}. */
    private static boolean relationIncludesNext(String parameters) {
        for (String parameter : parameters.split(";")) {
            int equals = parameter.indexOf('=');
            if (equals < 0 || !parameter.substring(0, equals).trim().equalsIgnoreCase("rel")) {
                continue;
            }
            String relations = parameter.substring(equals + 1).trim();
            if (relations.length() >= 2 && relations.startsWith("\"") && relations.endsWith("\"")) {
                relations = relations.substring(1, relations.length() - 1).trim();
            }
            for (String relation : relations.split("\\s+")) {
                if (relation.equalsIgnoreCase("next")) {
                    return true;
                }
            }
        }
        return false;
    }
}
