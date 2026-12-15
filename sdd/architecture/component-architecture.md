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
            Resp["GitHubResponse<br/>record"]
        end
        subgraph Repo["repository (TASK-002)"]
            Mapper["RepositoryMapper<br/>plain class, not a bean"]
            RepoTypes["RepositoryVisibility, RepositorySummary,<br/>RepositoryPage"]
        end
        subgraph Pag["pagination (TASK-002)"]
            PagTypes["PageRequest, PageInfo, LinkHeader"]
        end
    end

    YML[("application.yml")]
    JDK["java.net.http.HttpClient (JDK)"]
    Jackson["Jackson 3 JsonMapper<br/>(transitive via Spring AI)"]

    Main -->|bootstraps| Framework
    Scanner -->|"finds @McpTool methods"| RT
    McpServer -->|"checks arguments"| Validator
    McpServer -->|"invokes tools, exceptions become isError results"| RT
    RT -->|constructor injection| Client
    RT -->|"creates (field), list_repositories only"| Mapper
    RT -->|"parses input, reads hasNextPage"| PagTypes
    RT -->|uses| RepoTypes
    Client -->|constructor injection| Props
    Client -->|"getResponse returns"| Resp
    Mapper -->|"JSON tree in, JSON string out"| Jackson
    Mapper -->|builds| RepoTypes
    RepoTypes -->|"RepositoryPage holds PageInfo"| PagTypes
    YML -->|binds| Props
    Client -->|uses| JDK
```

Only `list_repositories` uses the `repository` and `pagination` packages. The other three tools call `GitHubApiClient.get` and return GitHub's body unchanged.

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
        -RepositoryMapper repositoryMapper
        +RepositoryTools(GitHubApiClient)
        +listRepositories(String visibility, Integer page, Integer perPage) String
        +getRepository(String owner, String repo) String
        +listIssues(String owner, String repo, String state) String
        +getIssue(String owner, String repo, int issueNumber) String
    }

    class GitHubApiClient {
        -GitHubProperties properties
        -HttpClient httpClient
        +GitHubApiClient(GitHubProperties)
        +get(String endpoint) String
        +getResponse(String endpoint) GitHubResponse
        -isRateLimitExceeded(HttpResponse~String~) boolean
        -createRateLimitException(HttpResponse~String~) IllegalStateException
    }

    class GitHubResponse {
        <<record>>
        int statusCode
        String body
        HttpHeaders headers
    }

    class PageRequest {
        <<record>>
        int page
        int perPage
        +int DEFAULT_PAGE$
        +int DEFAULT_PER_PAGE$
        +int MAX_PER_PAGE$
        +of(Integer page, Integer perPage)$ PageRequest
    }

    class PageInfo {
        <<record>>
        int page
        int perPage
        int itemCount
        boolean hasNextPage
        +of(PageRequest, int, boolean)$ PageInfo
    }

    class LinkHeader {
        +hasNext(HttpHeaders)$ boolean
    }

    class RepositoryVisibility {
        <<enumeration>>
        PUBLIC
        PRIVATE
        ALL
        +parse(String)$ RepositoryVisibility
        +apiValue() String
    }

    class RepositorySummary {
        <<record>>
        String name
        String fullName
        String description
        String visibility
        String htmlUrl
        String defaultBranch
        int openIssuesCount
        String updatedAt
    }

    class RepositoryPage {
        <<record>>
        List~RepositorySummary~ items
        PageInfo pagination
        Filter filter
    }

    class RepositoryMapper {
        -JsonMapper jsonMapper
        +toSummaries(String json) List~RepositorySummary~
        +toJson(RepositoryPage) String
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
    RepositoryTools --> RepositoryMapper : creates and uses
    RepositoryTools ..> RepositoryVisibility
    RepositoryTools ..> PageRequest
    RepositoryTools ..> LinkHeader
    GitHubApiClient --> GitHubProperties : reads
    GitHubApiClient ..> GitHubResponse : returns
    RepositoryMapper ..> RepositorySummary : builds
    RepositoryMapper ..> RepositoryPage : serialises
    RepositoryPage --> RepositorySummary
    RepositoryPage --> PageInfo
    PageInfo ..> PageRequest
```

`RepositoryPage.Filter` is a nested record `(visibility, affiliation)`; it is not drawn separately. The `PageRequest` constants are `DEFAULT_PAGE = 1`, `DEFAULT_PER_PAGE = 30` and `MAX_PER_PAGE = 35`.

## 3. Dependency direction

```mermaid
flowchart LR
    tools["package tools"] --> config["package config"]
    tools --> repository["package repository"]
    tools --> pagination["package pagination"]
    repository --> pagination
    repository --> jackson["tools.jackson (Jackson 3)"]
    pagination --> jdk
    config --> jdk["java.net.http"]
    tools --> springai["org.springframework.ai.mcp.annotation"]
    config --> springboot["org.springframework.boot / stereotype"]
```

Dependencies point one way: `tools` depends on `config`, `repository` and `pagination`; `repository` depends on `pagination`; `pagination` depends only on the JDK (`HttpHeaders`). There are no cycles. **[Implemented]**, checked by reading the imports in TASK-002 (feature SDD AC-19).
