# Simone: frontend engineer (`@reyes-simonejake`)

**Owns:** `frontend/`: pages, components, styles, client API calls, accessibility. Also future AI features (planned, not started).
**Does not edit:** `backend/`, `database/`, Docker files.
**Branch:** `fe/<ticket>-<name>`

## How a change is done

1. Read the ticket. If it came from Daniel, check the endpoint in Swagger before designing the UI.
2. Run `bash team/check.sh`.
3. Build it, including loading, empty and error states.
4. Open the page in a browser at desktop and phone width.
5. Run `npm run build && npm test && npm run lint`. Add no new lint errors.
6. Get a review pass, then open the PR to `dev` with screenshots.

If an endpoint is missing or has the wrong shape, open a ticket for Daniel. Never invent an endpoint or fake its data.

## Subagents (Claude Code)

| Agent | Model | Job | Skills, in order |
|---|---|---|---|
| `simone-ui-builder` | Sonnet | Builds pages and components | `frontend-design`, `react-patterns`, `tanstack-query-best-practices`, `impeccable` |
| `simone-ui-reviewer` | Opus | Read-only review before the PR | `typescript-react-reviewer`, `web-design-guidelines` |
| `simone-ai-engineer` | Opus | Plans AI features. Inactive until the client approves. | `claude-api`, `owasp-security` |

**MCP:** Context7 (current library docs) and Playwright (check pages in a browser), both in `.mcp.json`.

## Learning while building

Simone wants to master React, not only ship it. For each change, the assistant should:

- explain the approach **before** coding, in a few plain sentences
- name the one concept worth learning from it and point to the line that shows it
- offer to let Simone write a small part, then review it

| Step | Topic | Study it in this repo (`frontend/intelliquiz-frontend/src`) |
|---|---|---|
| 1 | Components, props, state | `components/common/`, `pages/participant/ParticipantLogin.tsx` |
| 2 | Effects, and when not to use one | `pages/superadmin/UsersPage.tsx`, which has a lint error to fix |
| 3 | Routing | `router/index.tsx` |
| 4 | Context | `contexts/AuthContext.tsx` |
| 5 | Server data with TanStack Query | `hooks/useQuizzes.ts`, `lib/queryClient.ts` |
| 6 | Live updates | `hooks/useSSE.ts`, `pages/player/PlayerGame.tsx` |
| 7 | Testing | `pages/auth/__tests__/UniversalLogin.test.tsx` |
