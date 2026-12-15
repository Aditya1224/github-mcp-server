# ADR-002: Client-controlled pagination with a server-enforced maximum

| Field | Value |
|---|---|
| Document Title | ADR-002: Client-controlled pagination with a server-enforced maximum |
| Document Type | ADR |
| Document ID | ADR-002 (formerly AD-02) |
| Version | 1.0 |
| Status | Accepted (2026-12-13) |
| Created Date | 2026-12-13 |
| Last Updated | 2026-12-16 |
| Author/Owner | Aditya1224 |
| Related Issues | [#2](https://github.com/Aditya1224/github-mcp-server/issues/2) (TASK-002), [#11](https://github.com/Aditya1224/github-mcp-server/issues/11) (TASK-007) |
| Related ADRs | [ADR-001](ADR-001-repository-access-scope.md) |
| Findings addressed | ARCH-03, ARCH-04 |

The text below is the record of AD-02 from the former decision register, unchanged except for its headings and links (TASK-012). Index: [Main System SDD §17.1](../SDD.md#171-adr-index).

## 1. Context
The list tools originally fetched one page of up to 100 items and silently dropped the rest (ARCH-03).

Rationale: The client, and through it the model, decides how much data it needs and can fetch more when it does. The server's limit stops any single response from growing without bound, which also limits payload size.

## 2. Decision
**Client-controlled pagination with a server-enforced maximum page size.**

## 3. Alternatives considered
Not documented in the decision record. The trade-off "Page size" in [Main System SDD §17.2](../SDD.md#172-design-trade-offs-not-registered-as-adrs) names clamping silently and a maximum of 100 as the alternatives to the chosen maximum of 35.

## 4. Consequences
- **[Implemented]** `GitHubApiClient.getResponse` returns status, body and response headers (`GitHubResponse`); `get` delegates to it and is unchanged for its callers.
- **[Implemented]** List tools return a structure (items, pagination, filter), not the raw GitHub array (ARCH-04).
- The generic `pagination` package is shared by both list tools.

## 5. Implementation
**[Implemented]** for `list_repositories` (TASK-002) and `list_issues` (TASK-007).

Behaviour as implemented (decisions of 2026-12-15, TASK-002):
- Optional `page` (default 1) and `perPage` (default 30) parameters.
- The server maximum `perPage` is **35**, a constant (`PageRequest.MAX_PER_PAGE`). A larger request is **rejected**, not reduced. 35 was chosen instead of GitHub's limit of 100 so that a full page stays within 100 KB even with escaped or multi-byte descriptions (TASK-002, deviation D-01).
- Each result tells the client whether **more pages are available** (`hasNextPage`), based on GitHub's `Link: rel="next"` header, so a list is never silently incomplete. **[Verified]** live (TASK-002).
- `list_issues` (TASK-007) uses the same `PageRequest`, `PageInfo` and `LinkHeader`. Because GitHub counts pull requests in its issue pages and the tool removes them, a page can hold fewer than `perPage` issues, or none, while `hasNextPage` is true; `excludedPullRequests` reports how many were removed.
