# Sequence Diagrams

Part of the [Software Design Document](../SDD.md).

Diagrams 1–4 show **current behaviour**, including the TASK-002 `list_repositories` (diagram 2). Steps marked [Verified] were observed at runtime; the evidence is recorded with the story that observed it (SDD Appendix A.3). Diagram 5 shows decision AD-02 in general form: **implemented** for `list_repositories` (diagram 2, TASK-002) and `list_issues` (TASK-007).

## 1. Application startup

```mermaid
sequenceDiagram
    autonumber
    participant C as MCP client
    participant J as JVM / Spring Boot
    participant P as GitHubProperties
    participant A as GitHubApiClient
    participant T as RepositoryTools, IssueTools
    participant S as Spring AI MCP server

    C->>J: spawn "java -jar github-mcp-server-0.0.1.jar" with GITHUB_TOKEN
    J->>J: load application.yml, web-application-type none
    J-->>C: [Verified] startup log lines on stderr (TASK-004)
    J->>P: bind github.api.* via @ConfigurationPropertiesScan
    Note over P: [Verified] validated (TASK-004): blank token, non-HTTPS URL or non-positive timeout stops startup
    J->>A: construct with GitHubProperties, build HttpClient with connectTimeout
    J->>T: construct with GitHubApiClient
    S->>T: annotation scanner finds 4 @McpTool methods
    S->>S: register tools, enable tools, resources, prompts, completions
    S->>S: open STDIO transport
    C->>S: initialize request
    S-->>C: [Verified] server info and capabilities
    C->>S: tools/list
    S-->>C: [Verified] 4 tools with schemas, list_repositories readOnlyHint true, the other three destructiveHint true
```

## 2. Tool call, success path (list_repositories, TASK-002)

```mermaid
sequenceDiagram
    autonumber
    participant C as MCP client
    participant S as Spring AI MCP server
    participant T as repository.RepositoryTools
    participant A as GitHubApiClient
    participant G as GitHub REST API

    C->>S: tools/call list_repositories {visibility, page, perPage}, all optional
    S->>S: check arguments against JSON schema (types)
    S->>T: listRepositories(visibility, page, perPage)
    T->>T: RepositoryVisibility.parse, then PageRequest.of (defaults all, 1, 30, maximum 35)
    alt invalid input
        T-->>S: IllegalArgumentException with fixed message, no GitHub call
        S-->>C: result isError true
    else valid input
        T->>A: getResponse("/user/repos?visibility=v&affiliation=owner&sort=full_name&direction=asc&per_page=n&page=p")
        A->>G: GET with Accept, Authorization Bearer, X-GitHub-Api-Version, User-Agent
        alt 200
            G-->>A: JSON array of owned repositories, optional Link header
            A-->>T: GitHubResponse(200, body, headers)
            T->>T: RepositoryMapper.toSummaries(body), 8 fields per item
            T->>T: LinkHeader.hasNext(headers) gives hasNextPage
            T->>T: RepositoryMapper.toJson(RepositoryPage)
            T-->>S: JSON string {items, pagination, filter}
            S-->>C: [Verified] tool result, 2.9 KB for 11 repositories
        else non-200 or transport failure
            A-->>T: exception from the existing mapping (diagram 3)
            S-->>C: result isError true
        end
    end
    opt hasNextPage is true and more data is needed
        C->>S: tools/call list_repositories with page + 1
    end
```

`get_repository` (TASK-008) calls `get(endpoint)` and maps the body with `RepositoryMapper.toDetail`; no tool returns the raw body. `get_issue` (TASK-007) also calls `get` and maps the body with `IssueMapper.toDetail`, rejecting a pull request; `list_issues` follows diagram 5. Endpoints:

| Tool | Endpoint built by `RepositoryTools` (`get_repository`) or `IssueTools` (issue tools) |
|---|---|
| `get_repository` | `/repos/{owner}/{repo}` |
| `list_issues` | `/repos/{owner}/{repo}/issues?state={state}&per_page={perPage}&page={page}` (through `getResponse`) |
| `get_issue` | `/repos/{owner}/{repo}/issues/{issueNumber}` |

## 3. Tool call, error paths

```mermaid
sequenceDiagram
    autonumber
    participant C as MCP client
    participant S as Spring AI MCP server
    participant T as RepositoryTools or IssueTools
    participant A as GitHubApiClient
    participant G as GitHub REST API

    C->>S: tools/call with arguments
    alt arguments fail JSON schema check
        S-->>C: [Verified] stderr WARN log line from ToolInputValidator (TASK-004)
        S-->>C: [Verified] result isError true, "Tool (name) input validation failed: ..."
    else arguments pass schema check
        S->>T: invoke tool method
        alt invalid input
            T-->>S: throw IllegalArgumentException
        else input valid
            T->>A: get(endpoint) or getResponse(endpoint)
            loop up to max-attempts (TASK-006)
                A->>G: GET endpoint
                G-->>A: HTTP status, or connection failure
                opt 502, 503, 504 or connection failure, and attempts left
                    A->>A: wait half to all of min(backoff x 2^(n-1), 4 x backoff)
                end
            end
            alt connection failure, read timeout or other I/O error
                A-->>T: IOException wrapped in IllegalStateException
            else thread interrupted (during send or wait)
                A->>A: restore interrupt flag
                A-->>T: IllegalStateException
            else response received (last attempt, or a status that is not retried)
                alt 200
                    A-->>T: body
                else 401
                    A-->>T: IllegalStateException, authentication failed
                else 403 or 429 and rate-limit signals
                    A-->>T: IllegalStateException, rate limit exceeded with retry hint
                else 403 without rate-limit signals
                    A-->>T: IllegalStateException, access forbidden
                else 404
                    A-->>T: IllegalArgumentException, resource not found
                else any other status
                    A-->>T: IllegalStateException with HTTP status
                end
            end
        end
        S-->>C: [Verified] on exception: result isError true, "Error invoking method: name" plus message
    end
```

**[Verified]** Spring AI turns every exception thrown by a tool into a normal JSON-RPC response whose result has `isError: true`. It never produces a JSON-RPC protocol error. The client sees only the message text, not the exception type (SDD §6.2).

## 4. Rate-limit decision (GitHubApiClient)

```mermaid
flowchart TD
    A["Status is 403 or 429"] --> B{"isRateLimitExceeded?<br/>status 429, or<br/>X-RateLimit-Remaining = 0, or<br/>Retry-After present, or<br/>body has 'secondary rate limit' or 'abuse detection'"}
    B -->|no| F["IllegalStateException:<br/>access forbidden, check token permissions"]
    B -->|yes| C{"Retry-After present?"}
    C -->|yes| P{"Value (TASK-006)"}
    P -->|"1-9 digits"| D["Message: retry after N seconds"]
    P -->|"RFC 1123 date"| Q["Message: retry after instant in UTC"]
    P -->|"anything else"| I
    C -->|no| E{"Remaining = 0 and<br/>X-RateLimit-Reset present?"}
    E -->|yes, numeric| G["Message: retry after reset time in UTC"]
    E -->|yes, not numeric| H["Message: reset header is invalid"]
    E -->|no| I["Message: wait at least 60 seconds"]
```

## 5. Client-controlled pagination (AD-02), general form

**Implemented for `list_repositories`** (diagram 2, TASK-002), with `page` default 1, `perPage` default 30 and maximum 35, larger values rejected (AD-02 in the [decision register](architecture-decisions.md#ad-02-client-controlled-pagination-with-a-server-enforced-maximum)). **Implemented for `list_issues`** (TASK-007), the instance shown below; it reuses the `pagination` package unchanged and removes pull requests after the page arrives.

```mermaid
sequenceDiagram
    autonumber
    participant C as MCP client
    participant S as Spring AI MCP server
    participant T as List tool
    participant A as GitHubApiClient
    participant G as GitHub REST API

    C->>S: tools/call list_issues with owner, repo, page, perPage
    S->>T: invoke tool
    T->>T: PageRequest.of(page, perPage): defaults, reject above the maximum
    T->>A: getResponse(endpoint with page and per_page)
    A->>G: GET
    G-->>A: 200 OK, JSON array, Link header
    A-->>T: GitHubResponse(body, headers)
    T->>T: IssueMapper: drop items with pull_request, map to IssueSummary; LinkHeader.hasNext(headers)
    T-->>S: items, page info, hasNextPage, excludedPullRequests
    S-->>C: tool result
    opt hasNextPage is true and more data is needed
        C->>S: tools/call list_issues with page + 1
    end
```
