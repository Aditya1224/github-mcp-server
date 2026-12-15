package com.aditya.github.mcp.repository;

import java.util.ArrayList;
import java.util.List;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Turns GitHub repository JSON into {@link RepositorySummary} records, and serialises a
 * {@link RepositoryPage} to the tool's JSON result (TASK-002 feature SDD §6, §9.3, §11.2).
 *
 * <p>A plain, stateless class rather than a Spring bean: {@code RepositoryTools} creates it
 * itself, so its {@code RepositoryTools(GitHubApiClient)} constructor stays unchanged
 * (implementation plan v0.2, rule R-3).
 *
 * <p>The body is read as a JSON tree and only allow-listed fields are copied, so new or
 * unknown GitHub fields can never fail a call.
 */
final class RepositoryMapper {

    static final String UNEXPECTED_RESPONSE = "Unexpected response from GitHub API.";

    private final JsonMapper jsonMapper = JsonMapper.shared();

    /**
     * Maps a GitHub JSON array of repository objects to summaries.
     *
     * @param json response body of a GitHub repository-list endpoint
     * @return the summaries, in the order GitHub returned them; never {@code null}
     * @throws IllegalStateException if the body is not a JSON array of objects. The message is
     *         fixed text: it never contains the response body, and no cause is attached,
     *         because parser messages can quote parts of the body.
     */
    public List<RepositorySummary> toSummaries(String json) {

        if (json == null) {
            throw unexpectedResponse();
        }

        JsonNode root;
        try {
            root = jsonMapper.readTree(json);
        } catch (JacksonException ex) {
            throw unexpectedResponse();
        }

        if (root == null || !root.isArray()) {
            throw unexpectedResponse();
        }

        List<RepositorySummary> summaries = new ArrayList<>(root.size());

        for (JsonNode node : root.values()) {
            if (!node.isObject()) {
                throw unexpectedResponse();
            }
            summaries.add(toSummary(node));
        }

        return List.copyOf(summaries);
    }

    /**
     * Serialises a page to the JSON returned by {@code list_repositories} (feature SDD §6.3).
     *
     * <p>The JSON is built field by field so that the field order is fixed by this code and does
     * not depend on Jackson's property-ordering defaults. {@code null} values are written as
     * JSON {@code null}, so every item always has the same eight fields.
     *
     * @param page the page to serialise
     * @return compact JSON text
     */
    public String toJson(RepositoryPage page) {

        ObjectNode root = jsonMapper.createObjectNode();

        ArrayNode items = root.putArray("items");
        for (RepositorySummary summary : page.items()) {
            ObjectNode item = items.addObject();
            putText(item, "name", summary.name());
            putText(item, "fullName", summary.fullName());
            putText(item, "description", summary.description());
            putText(item, "visibility", summary.visibility());
            putText(item, "htmlUrl", summary.htmlUrl());
            putText(item, "defaultBranch", summary.defaultBranch());
            item.put("openIssuesCount", summary.openIssuesCount());
            putText(item, "updatedAt", summary.updatedAt());
        }

        ObjectNode pagination = root.putObject("pagination");
        pagination.put("page", page.pagination().page());
        pagination.put("perPage", page.pagination().perPage());
        pagination.put("itemCount", page.pagination().itemCount());
        pagination.put("hasNextPage", page.pagination().hasNextPage());

        ObjectNode filter = root.putObject("filter");
        putText(filter, "visibility", page.filter().visibility());
        putText(filter, "affiliation", page.filter().affiliation());

        return jsonMapper.writeValueAsString(root);
    }

    /**
     * Maps a JSON object from {@code GET /repos/{owner}/{repo}} to a detail record (TASK-008).
     *
     * @throws IllegalStateException with a fixed message if the body is not a JSON object
     */
    RepositoryDetail toDetail(String json) {
        if (json == null) {
            throw unexpectedResponse();
        }
        JsonNode root;
        try {
            root = jsonMapper.readTree(json);
        } catch (JacksonException ex) {
            throw unexpectedResponse();
        }
        if (root == null || !root.isObject()) {
            throw unexpectedResponse();
        }
        List<String> topics = new ArrayList<>();
        JsonNode topicArray = root.get("topics");
        if (topicArray != null && topicArray.isArray()) {
            for (JsonNode topic : topicArray.values()) {
                if (topic.isString()) {
                    topics.add(topic.stringValue());
                }
            }
        }
        return new RepositoryDetail(
                toSummary(root),
                nestedText(root, "owner", "login"),
                text(root, "language"),
                topics,
                text(root, "homepage"),
                nestedText(root, "license", "spdx_id"),
                bool(root, "fork"),
                bool(root, "archived"),
                integer(root, "stargazers_count"),
                integer(root, "forks_count"),
                text(root, "created_at"),
                text(root, "pushed_at"));
    }

    /** Serialises one repository to the {@code get_repository} result (TASK-008 feature SDD §5.2), fields in fixed order. */
    String toJson(RepositoryDetail detail) {
        ObjectNode root = jsonMapper.createObjectNode();
        RepositorySummary summary = detail.summary();
        putText(root, "name", summary.name());
        putText(root, "fullName", summary.fullName());
        putText(root, "description", summary.description());
        putText(root, "visibility", summary.visibility());
        putText(root, "htmlUrl", summary.htmlUrl());
        putText(root, "defaultBranch", summary.defaultBranch());
        root.put("openIssuesCount", summary.openIssuesCount());
        putText(root, "updatedAt", summary.updatedAt());
        putText(root, "owner", detail.owner());
        putText(root, "language", detail.language());
        ArrayNode topics = root.putArray("topics");
        detail.topics().forEach(topics::add);
        putText(root, "homepage", detail.homepage());
        putText(root, "license", detail.license());
        root.put("fork", detail.fork());
        root.put("archived", detail.archived());
        root.put("stargazersCount", detail.stargazersCount());
        root.put("forksCount", detail.forksCount());
        putText(root, "createdAt", detail.createdAt());
        putText(root, "pushedAt", detail.pushedAt());
        return jsonMapper.writeValueAsString(root);
    }

    private static void putText(ObjectNode node, String field, String value) {
        if (value == null) {
            node.putNull(field);
        } else {
            node.put(field, value);
        }
    }

    private static RepositorySummary toSummary(JsonNode repository) {
        return new RepositorySummary(
                text(repository, "name"),
                text(repository, "full_name"),
                text(repository, "description"),
                text(repository, "visibility"),
                text(repository, "html_url"),
                text(repository, "default_branch"),
                integer(repository, "open_issues_count"),
                text(repository, "updated_at"));
    }

    /** String value of a field; {@code null} if it is missing, JSON null or not a string. */
    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isString() ? value.stringValue() : null;
    }

    /** Int value of a field; {@code 0} if it is missing, JSON null, not an integer or out of int range. */
    private static int integer(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isIntegralNumber() && value.canConvertToInt() ? value.intValue() : 0;
    }

    /** String field of a nested object; {@code null} if the object is missing or not an object (TASK-008). */
    private static String nestedText(JsonNode node, String object, String field) {
        JsonNode nested = node.get(object);
        return nested != null && nested.isObject() ? text(nested, field) : null;
    }

    /** Boolean value of a field; {@code false} if it is missing, JSON null or not a boolean (TASK-008). */
    private static boolean bool(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isBoolean() && value.booleanValue();
    }

    private static IllegalStateException unexpectedResponse() {
        return new IllegalStateException(UNEXPECTED_RESPONSE);
    }
}
