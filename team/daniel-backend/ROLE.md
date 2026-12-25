# Daniel: backend engineer (`@danielvictorioso`)

**Owns:** `backend/`, `database/`, `script/`, `IntelliQuizzPackage/`, Docker files: API, login and permissions, server, database, deployment.
**Does not edit:** `frontend/`.
**Branch:** `be/<ticket>-<name>`

## How a change is done

1. Read the ticket and run `bash team/check.sh`.
2. Work inside the right module (`auth`, `quiz`, `team`, `submission`, `realtime`, `scoreboard`, `user`, `backup`). Other modules use its facade and events, never its `internal` package.
3. Validate input and check permissions on the server. Hiding a button is not security.
4. Check the endpoint in Swagger, and run `./mvnw test`.
5. Open the PR to `dev`. List each endpoint: method, path, who can call it, request, response, errors.
6. If it needs UI, add the label **`needs-frontend`**. Simone gets a ticket when the PR merges.

Changing an existing response can break the UI. Say so clearly in the PR.

**Database changes:** Flyway is currently turned off and Hibernate updates the tables itself (`ddl-auto=update`). Describe every table or column change in the PR until the team decides whether to turn Flyway back on.

## Subagents (Claude Code)

| Agent | Model | Job | Skills, in order |
|---|---|---|---|
| `daniel-api-builder` | Opus | Endpoints, services, permissions, live updates | `springboot-patterns`, `api-design`, `springboot-security` |
| `daniel-db-engineer` | Sonnet | Entities, queries, indexes, seed data | `jpa-patterns`, `supabase-postgres-best-practices` |
| `daniel-backend-reviewer` | Opus | Read-only review before the PR | `springboot-security`, `owasp-security`, `springboot-verification` |

**MCP:** Context7 from `.mcp.json`. Optional: Postgres MCP, set up in [INTRO.md](../INTRO.md).
