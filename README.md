# IntelliQuiz

A live quiz system for school competitions. Admins create quizzes, a host runs them, and teams answer from their own devices.

**Stack:** React 19, TypeScript and Vite · Java 21 and Spring Boot 3.2 · PostgreSQL 16

## Team

| Role | Person |
|---|---|
| Frontend | Simone ([@reyes-simonejake](https://github.com/reyes-simonejake)) |
| Backend and database | Daniel ([@danielvictorioso](https://github.com/danielvictorioso)) |
| QA and releases | Ivan ([@delumen-ivan](https://github.com/delumen-ivan)) |

New on the team, or starting an AI chat? Read [team/INTRO.md](team/INTRO.md). How we work: [team/WORKFLOW.md](team/WORKFLOW.md).

## Run it

You need Docker, Java 21 and Node 22 or newer.

```bash
docker compose up -d db                  # database, port 5434
cd backend && ./mvnw spring-boot:run     # API, port 8090
# in a second terminal:
cd frontend/intelliquiz-frontend && npm ci && npm run dev   # http://localhost:5173
```

## Folders

| Folder | What is inside |
|---|---|
| `frontend/` | Web app |
| `backend/` | API |
| `database/` | Starting data, seed script and database checks |
| `document/` | Diagrams, setup guides and design guides |
| `IntelliQuizzPackage/` | Windows installer |
| `team/` | Roles, workflow and AI intro messages |
| `.claude/agents/` | Claude Code subagents for each role |
