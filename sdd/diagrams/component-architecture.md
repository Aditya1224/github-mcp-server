# Component Architecture

Part of the [Software Design Document](../SDD.md).

## 1. Component diagram

```mermaid
flowchart LR
    subgraph Framework["Spring AI MCP server (framework)"]
        Scanner["Annotation scanner<br/>annotation-scanner.enabled: true"]
        McpServer["MCP server, SYNC<br/>STDIO transport"]
        Validator["Tool input validator<br/>JSON schema check"]
    end

    subgraph App["com.aditya.github.mcp"]
        Main["GithubMcpServerApplication<br/>@SpringBootApplication<br/>@ConfigurationPropertiesScan"]
        subgraph Tools["tools"]
            RT["RepositoryTools<br/>@Component"]
        end
        subgraph Config["config"]
            Client["GitHubApiClient<br/>@Component"]
            Props["GitHubProperties<br/>@ConfigurationProperties github.api"]
        end
    end

    YML[("application.yml")]
    JDK["java.net.http.HttpClient (JDK)"]

    Main -->|bootstraps| Framework
    Scanner -->|"finds @McpTool methods"| RT
    McpServer -->|"checks arguments"| Validator
    McpServer -->|"invokes tools, exceptions become isError results"| RT
    RT -->|constructor injection| Client
    Client -->|constructor injection| Props
    YML -->|binds| Props
    Client -->|uses| JDK
```

**[Verified]** The framework checks tool arguments against the generated JSON schema before calling `RepositoryTools`. It also turns exceptions thrown by the tools into tool results with `isError: true` (SDD §13.1). The tool input validator's WARN log lines are written to stdout (SDD §11.1).

## 2. Class diagram

Only members that exist in the source are shown.

```mermaid
classDiagram
    class GithubMcpServerApplication {
        +main(args)$ void
    }

    class RepositoryTools {
        -GitHubApiClient gitHubApiClient
        +RepositoryTools(GitHubApiClient)
        +listRepositories(String owner) String
        +getRepository(String owner, String repo) String
        +listIssues(String owner, String repo, String state) String
        +getIssue(String owner, String repo, int issueNumber) String
    }

    class GitHubApiClient {
        -GitHubProperties properties
        -HttpClient httpClient
        +GitHubApiClient(GitHubProperties)
        +get(String endpoint) String
        -isRateLimitExceeded(HttpResponse~String~) boolean
        -createRateLimitException(HttpResponse~String~) IllegalStateException
    }

    class GitHubProperties {
        -String baseUrl
        -String token
        -Duration connectTimeout
        -Duration readTimeout
        +getBaseUrl() String
        +setBaseUrl(String) void
        +getToken() String
        +setToken(String) void
        +getConnectTimeout() Duration
        +setConnectTimeout(Duration) void
        +getReadTimeout() Duration
        +setReadTimeout(Duration) void
    }

    RepositoryTools --> GitHubApiClient : uses
    GitHubApiClient --> GitHubProperties : reads
```

## 3. Dependency direction

```mermaid
flowchart LR
    tools["package tools"] --> config["package config"]
    config --> jdk["java.net.http"]
    tools --> springai["org.springframework.ai.mcp.annotation"]
    config --> springboot["org.springframework.boot / stereotype"]
```

Dependencies point one way, from `tools` to `config`. There are no cycles.
