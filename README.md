# GitHub Requirements MCP Server

A [Model Context Protocol](https://modelcontextprotocol.io) (MCP) server that lets an AI assistant such as Claude Code read GitHub repositories and issues, as input for requirements engineering.

It is a headless Spring Boot application that speaks MCP over **STDIO**. The MCP client starts the JAR as a child process, discovers the tools, and calls them. Each tool validates its input, makes one authenticated `GET` request to the GitHub REST API, and returns GitHub's JSON response.

## Tools

All tools are read-only.

| Tool | Parameters | GitHub endpoint |
|---|---|---|
| `list_repositories` | `owner` (required) | `GET /users/{owner}/repos?type=public&per_page=100` |
| `get_repository` | `owner`, `repo` (required) | `GET /repos/{owner}/{repo}` |
| `list_issues` | `owner`, `repo` (required); `state` = `open` (default), `closed` or `all` | `GET /repos/{owner}/{repo}/issues?state={state}&per_page=100` |
| `get_issue` | `owner`, `repo`, `issueNumber` (required) | `GET /repos/{owner}/{repo}/issues/{issueNumber}` |

GitHub errors are turned into clear messages: authentication failure (401), missing permissions (403), not found (404), and primary or secondary rate limits (403/429, with the retry time when GitHub gives one).

## Tech stack

- Java 21
- Spring Boot 4.1.2
- Spring AI 2.0.0 (`spring-ai-starter-mcp-server`, STDIO, synchronous)
- JDK `java.net.http.HttpClient` for GitHub API calls
- Maven (wrapper included)

## Prerequisites

- JDK 21
- A GitHub Personal Access Token with read access to the repositories you want to query

## Build

```bash
./mvnw clean package
```

On Windows use `mvnw.cmd`. The JAR is written to `target/github-mcp-server-0.0.1.jar`.

## Configuration

Settings live in `src/main/resources/application.yml`:

| Property | Default | Description |
|---|---|---|
| `github.api.base-url` | `https://api.github.com` | GitHub REST API base URL |
| `github.api.token` | `${GITHUB_TOKEN}` | Token, read from the `GITHUB_TOKEN` environment variable |
| `github.api.connect-timeout` | `10s` | HTTP connect timeout |
| `github.api.read-timeout` | `20s` | HTTP read timeout |

Logs are written to `logs/github-mcp-server.log`.

Never commit your token. Set it in the environment:

```bash
export GITHUB_TOKEN=<your-token>        # bash
```
```powershell
$env:GITHUB_TOKEN = "<your-token>"      # PowerShell
```

## Use with an MCP client

Register the server in your client's MCP configuration, for example `.mcp.json` for Claude Code:

```json
{
  "mcpServers": {
    "github-requirements": {
      "command": "java",
      "args": ["-jar", "/absolute/path/to/target/github-mcp-server-0.0.1.jar"],
      "env": {
        "GITHUB_TOKEN": "${GITHUB_TOKEN}"
      }
    }
  }
}
```

The `.mcp.json` in this repository uses an absolute Windows path; change it to match your machine.

## Tests

```bash
./mvnw test
```

| Test class | What it covers |
|---|---|
| `GithubMcpServerApplicationTests` | The Spring context starts and the MCP tools register |
| `GitHubApiClientMockTest` | Status-code and rate-limit handling of `GitHubApiClient`, against a local JDK `HttpServer` stub |
| `GitHubApiClientIntegrationTest` | Real authentication against GitHub. Skipped when `GITHUB_TOKEN` is not set. |

## Project structure

```
src/main/java/com/aditya/github/mcp/
├── GithubMcpServerApplication.java   # Spring Boot entry point
├── config/
│   ├── GitHubApiClient.java          # Authenticated GitHub REST client and error mapping
│   └── GitHubProperties.java         # github.api.* configuration properties
└── tools/
    └── RepositoryTools.java          # The four MCP tools
sdd/                                  # Software Design Document, architecture review, diagrams
.claude/                              # Claude Code agent and skills for this project
```

## Known limitations

- Lists return at most 100 items; there is no pagination yet.
- Tool results are GitHub's raw JSON, which can be large.
- `list_repositories` returns public repositories only.
- `list_issues` includes pull requests, as the GitHub issues endpoint does.
- The server starts without a token; a missing or invalid token shows up on the first call.

See [`sdd/SDD.md`](sdd/SDD.md) for the full design and [`sdd/architecture-review.md`](sdd/architecture-review.md) for the review findings and planned improvements.
