package com.aditya.github.mcp.issue;

import java.util.ArrayList;
import java.util.List;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Turns GitHub issue JSON into {@link IssueSummary} and {@link IssueDetail} records and writes
 * the tool results (TASK-007 feature SDD §5.2, §5.3).
 *
 * <p>Same rules as {@code RepositoryMapper}: the body is read as a JSON tree, only allow-listed
 * fields are copied, missing or wrongly typed values become {@code null}, {@code 0} or an
 * empty list, and an unexpected body fails with a fixed message that never quotes it.
 *
 * <p>GitHub's issues endpoints also return pull requests; they carry a {@code pull_request}
 * object (checked live in TASK-007 step 0) and are removed or rejected here.
 */
final class IssueMapper {

    static final String UNEXPECTED_RESPONSE = "Unexpected response from GitHub API.";
    static final String PULL_REQUEST_REJECTED = "Issue number refers to a pull request.";

    /** Issues of one GitHub page, and how many pull requests were removed from it. */
    record IssueList(List<IssueSummary> issues, int excludedPullRequests) {

        IssueList {
            issues = List.copyOf(issues);
        }
    }

    private final JsonMapper jsonMapper = JsonMapper.shared();

    /**
     * Maps a JSON array from {@code GET /repos/{owner}/{repo}/issues}, removing pull requests.
     *
     * @throws IllegalStateException with a fixed message if the body is not a JSON array of objects
     */
    IssueList toSummaries(String json) {
        JsonNode root = parse(json);
        if (!root.isArray()) {
            throw unexpectedResponse();
        }
        List<IssueSummary> issues = new ArrayList<>(root.size());
        int pullRequests = 0;
        for (JsonNode node : root.values()) {
            if (!node.isObject()) {
                throw unexpectedResponse();
            }
            if (isPullRequest(node)) {
                pullRequests++;
            } else {
                issues.add(toSummary(node));
            }
        }
        return new IssueList(issues, pullRequests);
    }

    /**
     * Maps a JSON object from {@code GET /repos/{owner}/{repo}/issues/{number}}.
     *
     * @throws IllegalArgumentException {@value #PULL_REQUEST_REJECTED} if the number is a pull request
     * @throws IllegalStateException    with a fixed message if the body is not a JSON object
     */
    IssueDetail toDetail(String json) {
        JsonNode root = parse(json);
        if (!root.isObject()) {
            throw unexpectedResponse();
        }
        if (isPullRequest(root)) {
            throw new IllegalArgumentException(PULL_REQUEST_REJECTED);
        }
        return new IssueDetail(
                toSummary(root),
                text(root, "state_reason"),
                text(root, "closed_at"),
                names(root.get("assignees"), "login"),
                text(root.get("milestone"), "title"),
                text(root, "body"));
    }

    /** Serialises a page to the {@code list_issues} result (feature SDD §5.2), fields in fixed order. */
    String toJson(IssuePage page) {
        ObjectNode root = jsonMapper.createObjectNode();
        ArrayNode items = root.putArray("items");
        for (IssueSummary summary : page.items()) {
            putSummary(items.addObject(), summary);
        }
        ObjectNode pagination = root.putObject("pagination");
        pagination.put("page", page.pagination().page());
        pagination.put("perPage", page.pagination().perPage());
        pagination.put("itemCount", page.pagination().itemCount());
        pagination.put("hasNextPage", page.pagination().hasNextPage());
        root.putObject("filter").put("state", page.state());
        root.put("excludedPullRequests", page.excludedPullRequests());
        return jsonMapper.writeValueAsString(root);
    }

    /** Serialises one issue to the {@code get_issue} result (feature SDD §5.3), fields in fixed order. */
    String toJson(IssueDetail detail) {
        ObjectNode root = jsonMapper.createObjectNode();
        putSummary(root, detail.summary());
        putText(root, "stateReason", detail.stateReason());
        putText(root, "closedAt", detail.closedAt());
        putList(root, "assignees", detail.assignees());
        putText(root, "milestone", detail.milestone());
        putText(root, "body", detail.body());
        return jsonMapper.writeValueAsString(root);
    }

    private JsonNode parse(String json) {
        if (json == null) {
            throw unexpectedResponse();
        }
        JsonNode root;
        try {
            root = jsonMapper.readTree(json);
        } catch (JacksonException ex) {
            throw unexpectedResponse();
        }
        if (root == null) {
            throw unexpectedResponse();
        }
        return root;
    }

    private static boolean isPullRequest(JsonNode issue) {
        JsonNode pullRequest = issue.get("pull_request");
        return pullRequest != null && !pullRequest.isNull();
    }

    private static IssueSummary toSummary(JsonNode issue) {
        return new IssueSummary(
                integer(issue, "number"),
                text(issue, "title"),
                text(issue, "state"),
                text(issue.get("user"), "login"),
                names(issue.get("labels"), "name"),
                integer(issue, "comments"),
                text(issue, "created_at"),
                text(issue, "updated_at"),
                text(issue, "html_url"));
    }

    private static void putSummary(ObjectNode node, IssueSummary summary) {
        node.put("number", summary.number());
        putText(node, "title", summary.title());
        putText(node, "state", summary.state());
        putText(node, "author", summary.author());
        putList(node, "labels", summary.labels());
        node.put("comments", summary.comments());
        putText(node, "createdAt", summary.createdAt());
        putText(node, "updatedAt", summary.updatedAt());
        putText(node, "htmlUrl", summary.htmlUrl());
    }

    private static void putText(ObjectNode node, String field, String value) {
        if (value == null) {
            node.putNull(field);
        } else {
            node.put(field, value);
        }
    }

    private static void putList(ObjectNode node, String field, List<String> values) {
        ArrayNode array = node.putArray(field);
        values.forEach(array::add);
    }

    /**
     * Names from an array of objects ({@code field} of each object). Plain strings are accepted
     * too, as GitHub's schema allows them for labels; anything else is skipped.
     */
    private static List<String> names(JsonNode array, String field) {
        if (array == null || !array.isArray()) {
            return List.of();
        }
        List<String> names = new ArrayList<>(array.size());
        for (JsonNode element : array.values()) {
            String name = element.isString() ? element.stringValue() : text(element, field);
            if (name != null) {
                names.add(name);
            }
        }
        return names;
    }

    /** String value of a field of an object; {@code null} if the node is not an object, or the field is missing or not a string. */
    private static String text(JsonNode node, String field) {
        if (node == null || !node.isObject()) {
            return null;
        }
        JsonNode value = node.get(field);
        return value != null && value.isString() ? value.stringValue() : null;
    }

    /** Int value of a field; {@code 0} if it is missing, JSON null, not an integer or out of int range. */
    private static int integer(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isIntegralNumber() && value.canConvertToInt() ? value.intValue() : 0;
    }

    private static IllegalStateException unexpectedResponse() {
        return new IllegalStateException(UNEXPECTED_RESPONSE);
    }
}
