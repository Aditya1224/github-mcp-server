# System Architecture

Part of the [Software Design Document](../SDD.md).

## 1. System context

The server runs as a child process of an MCP client (for example Claude Code, launched from `.mcp.json`). The client and server talk JSON-RPC over the process's standard input and output. The server calls the GitHub REST API over HTTPS.

```mermaid
flowchart LR
    User["Developer / AI user"]
    Client["MCP client<br/>e.g. Claude Code"]
    subgraph Proc["JVM process: github-mcp-server-0.0.1.jar"]
        Server["Spring AI MCP server<br/>SYNC, STDIO transport"]
    end
    GitHub["GitHub REST API<br/>https://api.github.com"]
    Env[("Environment variable<br/>GITHUB_TOKEN")]
    Log[("~/.github-mcp-server/logs/<br/>github-mcp-server.log")]

    User -->|prompt| Client
    Client -->|"spawns: java -jar"| Proc
    Client <-->|"JSON-RPC only, over stdin/stdout"| Server
    Server -.->|"log lines on stderr"| Client
    Server -->|"HTTPS GET, Bearer token"| GitHub
    Env -.->|"validated at startup"| Server
    Server -.->|"writes log file"| Log
```

**[Verified]** Since TASK-004, stdout carries only JSON-RPC messages; console log lines go to stderr and to the log file (SDD §11.1). Before TASK-004, 14 of 20 stdout lines in the review probe were log lines (L11, resolved).

**[Verified]** Since TASK-004, the server refuses to start when `GITHUB_TOKEN` is not set or the base URL is not HTTPS (SDD §10.3).

## 2. Deployment view

```mermaid
flowchart TB
    subgraph Dev["Developer workstation"]
        direction TB
        MCPJSON[".mcp.json<br/>command: java -jar target/github-mcp-server-0.0.1.jar<br/>env: GITHUB_TOKEN"]
        ClientProc["MCP client process"]
        ServerProc["github-mcp-server JVM<br/>Java 21, Spring Boot 4.1.2, Spring AI 2.0.0<br/>web-application-type: none"]
        LogFile[("~/.github-mcp-server/logs/github-mcp-server.log<br/>or GITHUB_MCP_LOG_DIR")]
        MCPJSON --> ClientProc
        ClientProc -->|"stdin/stdout pipes (JSON-RPC), stderr (logs)"| ServerProc
        ServerProc --> LogFile
    end
    GH["api.github.com"]
    ServerProc -->|"HTTPS :443"| GH
```

Notes:

- No HTTP port is opened: `spring.main.web-application-type: none`.
- One server process serves one MCP client. There is no shared or remote deployment in the current implementation.
- The architectural decisions AD-01 (repository access) and AD-02 (pagination) in SDD §2.3 do not change this topology. They change tool behaviour only; TASK-002 implemented them for `list_repositories` without changing the deployment.

## 3. Logical layers

```mermaid
flowchart TB
    L1["Transport and protocol layer<br/>Spring AI MCP server auto-configuration<br/>(framework, not project code)"]
    L2["Tool layer<br/>repository.RepositoryTools, issue.IssueTools<br/>@McpTool methods, input validation"]
    L2b["Mapping and paging (TASK-002, list_repositories)<br/>repository.*: visibility, DTOs, JSON mapping<br/>pagination.*: PageRequest, PageInfo, LinkHeader"]
    L3["Integration layer<br/>github.GitHubApiClient, GitHubResponse<br/>HTTP, auth headers, status mapping"]
    L4["Configuration layer<br/>github.GitHubProperties<br/>application.yml, github.api.*"]
    L1 --> L2 --> L3
    L2 --> L2b
    L4 -.-> L3
```

The mapping and paging layer is used only by `list_repositories`. The other tools pass GitHub's body through unchanged.
