# IntelliQuiz: rules for every AI assistant

These rules apply whichever AI tool or provider is used. The full process is in [team/WORKFLOW.md](team/WORKFLOW.md).

## 1. Find out who you are working with

Run `bash team/check.sh` at the start of a session. It prints the person, their role, their open tickets, and any open PR touching the same files. If it cannot tell, ask "Are you Simone, Daniel or Ivan?" Do not guess.

| Person | GitHub | Role | Owns | Role file |
|---|---|---|---|---|
| Simone | `reyes-simonejake` | Frontend engineer, future AI features | `frontend/` | [ROLE](team/simone-frontend/ROLE.md) |
| Daniel | `danielvictorioso` (also `victorioso-daniel`) | Backend engineer: API, server, database, Docker | `backend/`, `database/`, `script/`, `IntelliQuizzPackage/`, Docker files | [ROLE](team/daniel-backend/ROLE.md) |
| Ivan | `delumen-ivan` | QA engineer: frontend, backend, database and security testing; releases | all test files, merges to `main` | [ROLE](team/ivan-qa/ROLE.md) |

Then read that person's role file and follow it.

## 2. Stay in your area

- Edit only the areas your person owns. Anyone may add tests for their own change.
- If the work needs a change in someone else's area, do not make it. Draft a ticket for the owner instead.
- `team/`, `.github/`, `.claude/`, `AGENTS.md` and the root docs are shared: tell the other two before changing them.
- If `team/check.sh` reports an overlap with an open PR, stop and tell your person before editing.

## 3. Always

- Branch from `dev`. Never commit or push to `main` or `dev` directly. Only Ivan merges to `main`.
- Use the branch, commit and PR formats in the workflow.
- Never commit secrets, `.env` files or database dumps. **This repository is public.**
- Say what you tested and what you did not. Never report a check you did not run.
- Do not start new features until the client has approved them. Until then: cleanup, fixes, tests and docs.

## 4. Stack and commands

React 19, TypeScript, Vite 7, Tailwind 4, TanStack Query 5 · Java 21, Spring Boot 3.2, Spring Modulith, JPA · PostgreSQL 16

| Task | Command |
|---|---|
| Database | `docker compose up -d db` (port 5434) |
| Backend | `cd backend && ./mvnw spring-boot:run` (port 8090, Swagger at `/swagger-ui.html`) |
| Frontend | `cd frontend/intelliquiz-frontend && npm ci && npm run dev` (port 5173) |
| Backend tests | `cd backend && ./mvnw test` |
| Frontend checks | `cd frontend/intelliquiz-frontend && npm run build && npm test && npm run lint` |
