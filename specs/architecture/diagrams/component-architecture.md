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
        Main["GitHubMcpServerApplication<br/>@SpringBootApplication<br/>@ConfigurationPropertiesScan"]
        subgraph Issue["issue (TASK-005)"]
            IT["IssueTools<br/>@Component"]
            IssueMap["IssueMapper<br/>plain class, not a bean (TASK-007)"]
            IssueTypes["IssueSummary, IssueDetail,<br/>IssuePage (package-private)"]
        end
        subgraph Config["github (was config)"]
            Client["GitHubApiClient<br/>@Component"]
            Props["GitHubProperties<br/>@ConfigurationProperties github.api"]
            Resp["GitHubResponse<br/>record"]
        end
        subgraph Repo["repository"]
            RT["RepositoryTools<br/>@Component"]
            Mapper["RepositoryMapper<br/>plain class, not a bean"]
            RepoTypes["RepositoryVisibility, RepositorySummary,<br/>RepositoryPage, RepositoryDetail (TASK-008)<br/>(package-private)"]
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
    Scanner -->|"finds @McpTool methods"| IT
    McpServer -->|"checks arguments"| Validator
    McpServer -->|"invokes tools, exceptions become isError results"| RT
    RT -->|constructor injection| Client
    McpServer -->|"invokes tools"| IT
    IT -->|constructor injection| Client
    IT -->|"creates (field)"| IssueMap
    IT -->|"parses input, reads hasNextPage (TASK-007)"| PagTypes
    IssueMap -->|"JSON tree in, JSON string out"| Jackson
    IssueMap -->|"builds; removes pull requests"| IssueTypes
    IssueTypes -->|"IssuePage holds PageInfo"| PagTypes
    RT -->|"creates (field); both tools (get_repository since TASK-008)"| Mapper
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

**[Verified]** The framework checks tool arguments against the generated JSON schema before calling `RepositoryTools` or `IssueTools`. It also turns exceptions thrown by the tools into tool results with `isError: true` (SDD §12.1). The tool input validator's WARN log lines go to stderr and the log file (TASK-004, SDD §13.1).

## 2. Class diagram

Only members that exist in the source are shown.

```mermaid
classDiagram
    class GitHubMcpServerApplication {
        +main(args)$ void
    }

    class RepositoryTools {
        -GitHubApiClient gitHubApiClient
        -RepositoryMapper repositoryMapper
        +RepositoryTools(GitHubApiClient)
        +listRepositories(String visibility, Integer page, Integer perPage) String
        +getRepository(String owner, String repo) String
    }

    class IssueTools {
        -GitHubApiClient gitHubApiClient
        -IssueMapper issueMapper
        +IssueTools(GitHubApiClient)
        +listIssues(String owner, String repo, String state, Integer page, Integer perPage) String
        +getIssue(String owner, String repo, int issueNumber) String
    }

    class GitHubApiClient {
        -GitHubProperties properties
        -HttpClient httpClient
        +GitHubApiClient(GitHubProperties)
        +get(String endpoint) String
        +getResponse(String endpoint) GitHubResponse
        -send(String endpoint) HttpResponse~String~
        -toResult(HttpResponse~String~) GitHubResponse
        ~isRetryable(int)$ boolean
        ~isRetryable(IOException)$ boolean
        -pause(int attempt) void
        ~backoffMillis(long, int, double)$ long
        -isRateLimitExceeded(HttpResponse~String~) boolean
        -createRateLimitException(HttpResponse~String~) IllegalStateException
        ~retryAfterText(String)$ String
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
        +toDetail(String json) RepositoryDetail
        +toJson(RepositoryDetail) String
    }

    class IssueMapper {
        -JsonMapper jsonMapper
        +toSummaries(String json) IssueList
        +toDetail(String json) IssueDetail
        +toJson(IssuePage) String
        +toJson(IssueDetail) String
    }

    class GitHubProperties {
        -String baseUrl
        -String token
        -Duration connectTimeout
        -Duration readTimeout
        -int maxAttempts
        -Duration retryBackoff
        +getBaseUrl() String
        +setBaseUrl(String) void
        +getToken() String
        +setToken(String) void
        +getConnectTimeout() Duration
        +setConnectTimeout(Duration) void
        +getReadTimeout() Duration
        +setReadTimeout(Duration) void
        +getMaxAttempts() int
        +setMaxAttempts(int) void
        +getRetryBackoff() Duration
        +setRetryBackoff(Duration) void
    }

    RepositoryTools --> GitHubApiClient : uses
    IssueTools --> GitHubApiClient : uses
    IssueTools --> IssueMapper : creates and uses
    IssueTools ..> PageRequest
    IssueTools ..> LinkHeader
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
    subgraph Features["feature packages"]
        repository["package repository"]
        issue["package issue"]
    end
    subgraph Shared["shared packages"]
        github["package github"]
        pagination["package pagination"]
    end
    repository --> github
    repository --> pagination
    issue --> github
    repository --> jackson["tools.jackson (Jackson 3)"]
    repository --> springai["org.springframework.ai.mcp.annotation"]
    issue --> springai
    pagination --> jdk["java.net.http"]
    github --> jdk
    github --> springboot["org.springframework.boot / stereotype"]
```

**[Implemented] Package by feature (TASK-005).** A feature package (`repository`, `issue`) may use `github` and `pagination`, never another feature package. `github` and `pagination` use no other project package. There are no cycles. Checked on every build by `PackageDependencyTest` (TASK-005 T-ARCH-01), which also fails on an unknown package, so a new feature must add itself to the rules.
