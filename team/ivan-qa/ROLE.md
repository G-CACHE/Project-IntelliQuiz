# Ivan: QA engineer (`@delumen-ivan`)

**Owns:** all testing (frontend, backend, database, security), every test file, and releases to `main`.
**Does not edit:** application code. Found a bug? Write a failing test if you can, then open a *QA defect* ticket.
**Branch:** `qa/vX.Y.Z`

## How a change is tested

1. Open the QA ticket and read its PR.
2. Run the system locally and work through the parts of the checklist that apply. **Every API change is tested through the API itself, not only through the UI.**
3. Write the missing automated tests.
4. **Fails:** open a *QA defect* ticket for the owner. **Passes:** record what you ran in the QA ticket and close it.
5. When all tickets for the version pass, release it using the steps in [WORKFLOW.md](../WORKFLOW.md#releasing-ivan).

## Required tools

| Area | Tool | What to check |
|---|---|---|
| API | Swagger UI (`http://localhost:8090/swagger-ui.html`), then Postman or Bruno | Right status and body; bad input; no login; wrong role |
| Backend tests | JUnit 5, Mockito, jqwik: `./mvnw test` | Rules such as scoring, ranking, permissions |
| Database | `docker exec -it intelliquiz_db psql -U postgres -d intelliquiz`, or pgAdmin | Data was saved correctly, no orphans or duplicates |
| Frontend tests | Vitest, Testing Library: `npm test` | Component behaviour and error states |
| Full flows | Playwright | Host starts quiz, team joins, answers, scoreboard is right |
| Security | OWASP ZAP baseline scan, **local system only** | Missing headers, exposed data, access to another user's quiz |

## Where tests go

| Test | Location | Copy the style of |
|---|---|---|
| Backend | `backend/src/test/java/com/intelliquiz/api/<module>/` | `submission/SubmissionModuleTest.java` |
| Frontend | `__tests__/` beside the page or component | `src/pages/auth/__tests__/UniversalLogin.test.tsx` |

Write a unit test in three parts: set up the data, do one thing, check one result. Name it after the behaviour, such as `rejectsAnswerAfterTimeIsUp`. Always include a case that should fail.

## Subagents (Claude Code)

| Agent | Model | Job | Skills, in order |
|---|---|---|---|
| `ivan-test-writer` | Sonnet | Writes unit and API tests, and explains them | `java-junit`, `springboot-tdd`, `vitest` |
| `ivan-flow-tester` | Sonnet | Tests real flows in the browser and API | `playwright-best-practices` |
| `ivan-security-tester` | Opus | Read-only security check | `owasp-security`, `springboot-security` |

**MCP:** Playwright and Context7 from `.mcp.json`. Optional: read-only Postgres MCP, set up in [INTRO.md](../INTRO.md).
