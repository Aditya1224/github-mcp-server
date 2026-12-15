# Sequence Diagrams

Part of the [Software Design Document](../SDD.md).

Diagrams 1–4 show **current behaviour**. Steps marked [Verified] were observed in the runtime probe (SDD §14.3). Diagram 5 is **[Proposed]**: it shows the target design from decision AD-02 and is not implemented.

## 1. Application startup

```mermaid
sequenceDiagram
    autonumber
    participant C as MCP client
    participant J as JVM / Spring Boot
    participant P as GitHubProperties
    participant A as GitHubApiClient
    participant T as RepositoryTools
    participant S as Spring AI MCP server

    C->>J: spawn "java -jar github-mcp-server-0.0.1.jar" with GITHUB_TOKEN
    J->>J: load application.yml, web-application-type none
    J-->>C: [Verified] startup log lines on stdout (L11)
    J->>P: bind github.api.* via @ConfigurationPropertiesScan
    Note over P: [Verified] no check on token, startup succeeds without GITHUB_TOKEN
    J->>A: construct with GitHubProperties, build HttpClient with connectTimeout
    J->>T: construct with GitHubApiClient
    S->>T: annotation scanner finds 4 @McpTool methods
    S->>S: register tools, enable tools, resources, prompts, completions
    S->>S: open STDIO transport
    C->>S: initialize request
    S-->>C: [Verified] server info and capabilities
    C->>S: tools/list
    S-->>C: [Verified] 4 tools with schemas, all annotated destructiveHint true
```

## 2. Tool call, success path (list_repositories)

```mermaid
sequenceDiagram
    autonumber
    participant C as MCP client
    participant S as Spring AI MCP server
    participant T as RepositoryTools
    participant A as GitHubApiClient
    participant G as GitHub REST API

    C->>S: tools/call list_repositories with owner
    S->>S: check arguments against JSON schema
    S->>T: listRepositories(owner)
    T->>T: reject blank owner, trim, check regex
    T->>A: get("/users/{owner}/repos?type=public&per_page=100")
    A->>G: GET with Accept, Authorization Bearer, X-GitHub-Api-Version, User-Agent
    G-->>A: 200 OK, JSON array, public repositories only, first page
    A-->>T: raw response body as String, headers dropped
    T-->>S: raw JSON String
    S-->>C: tool result with JSON text, about 450 KB for 75 repositories
```

The other three tools follow the same path with a different endpoint:

| Tool | Endpoint built by `RepositoryTools` |
|---|---|
| `get_repository` | `/repos/{owner}/{repo}` |
| `list_issues` | `/repos/{owner}/{repo}/issues?state={state}&per_page=100` |
| `get_issue` | `/repos/{owner}/{repo}/issues/{issueNumber}` |

## 3. Tool call, error paths

```mermaid
sequenceDiagram
    autonumber
    participant C as MCP client
    participant S as Spring AI MCP server
    participant T as RepositoryTools
    participant A as GitHubApiClient
    participant G as GitHub REST API

    C->>S: tools/call with arguments
    alt arguments fail JSON schema check
        S-->>C: [Verified] stdout WARN log line from ToolInputValidator
        S-->>C: [Verified] result isError true, "Tool (name) input validation failed: ..."
    else arguments pass schema check
        S->>T: invoke tool method
        alt invalid input
            T-->>S: throw IllegalArgumentException
        else input valid
            T->>A: get(endpoint)
            alt network failure
                A-->>T: IOException wrapped in IllegalStateException
            else thread interrupted
                A->>A: restore interrupt flag
                A-->>T: IllegalStateException
            else response received
                A->>G: GET endpoint
                G-->>A: HTTP status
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

**[Verified]** Spring AI turns every exception thrown by a tool into a normal JSON-RPC response whose result has `isError: true`. It never produces a JSON-RPC protocol error. The client sees only the message text, not the exception type (SDD §13.1).

## 4. Rate-limit decision (GitHubApiClient)

```mermaid
flowchart TD
    A["Status is 403 or 429"] --> B{"isRateLimitExceeded?<br/>status 429, or<br/>X-RateLimit-Remaining = 0, or<br/>Retry-After present, or<br/>body has 'secondary rate limit' or 'abuse detection'"}
    B -->|no| F["IllegalStateException:<br/>access forbidden, check token permissions"]
    B -->|yes| C{"Retry-After present?"}
    C -->|yes| D["Message: retry after N seconds"]
    C -->|no| E{"Remaining = 0 and<br/>X-RateLimit-Reset present?"}
    E -->|yes, numeric| G["Message: retry after reset time in UTC"]
    E -->|yes, not numeric| H["Message: reset header is invalid"]
    E -->|no| I["Message: wait at least 60 seconds"]
```

## 5. [Proposed] Client-controlled pagination (AD-02)

**Not implemented.** This shows the target behaviour of decision AD-02 (SDD §2.3). Parameter names, defaults and the maximum value are still open (SDD Appendix A, A10).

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
    T->>T: apply defaults, enforce server maximum on perPage
    T->>A: get endpoint with page and per_page
    A->>G: GET
    G-->>A: 200 OK, JSON array, Link header
    A-->>T: body and headers
    T->>T: map to compact records, read rel="next" from Link header
    T-->>S: items plus page info, hasNextPage true or false
    S-->>C: tool result
    opt hasNextPage is true and more data is needed
        C->>S: tools/call list_issues with page + 1
    end
```
