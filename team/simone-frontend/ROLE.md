# Simone: frontend engineer (`@reyes-simonejake`)

**Owns:** `frontend/`: pages, components, styles, client API calls, accessibility. Also future AI features (planned, not started).
**Does not edit:** `backend/`, `database/`, Docker files.
**Branch:** `fe/<ticket>-<name>`

## How a change is done

1. Read the ticket. If it came from Daniel, check the endpoint in Swagger before designing the UI.
2. Run `bash team/check.sh`.
3. Build it with the UI skill pipeline below, including loading, empty and error states.
4. Run `npm run build && npm test && npm run lint`. Add no new lint errors.
5. Get a review pass from `simone-ui-reviewer`, then open the PR to `dev` and hand it over.

If an endpoint is missing or has the wrong shape, open a ticket for Daniel. Never invent an endpoint or fake its data.

## UI skill pipeline

Invoke each skill that applies, in this order. Small fixes can start at step 3. Say in the PR which ones were used and what they changed.

| Step | Skill or tool | Used for |
|---|---|---|
| 1 | `ui-ux-pro-max` | Layout, hierarchy, and which states the screen needs |
| 2 | `frontend-design` | A clear character for the screen, within the IntelliQuiz look |
| 3 | `react-patterns`, `tanstack-query-best-practices` | Component structure and server data |
| 4 | `dataviz` | Only for charts and score tiles |
| 5 | Playwright MCP | Look at the page at desktop and phone width, in every state |
| 6 | `impeccable` | Critique and polish what step 5 showed |
| 7 | `web-design-guidelines` | Accessibility: contrast, labels, focus, touch targets |
| 8 | `typescript-react-reviewer` | Final code review |

Keep the maroon and gold tokens in `src/styles/variables.css`. Do not add a new palette or component library as part of another ticket.

## Handover

| From → to | When | What must be in it |
|---|---|---|
| Daniel → Simone | The backend PR with `needs-frontend` is merged to `dev` | Method, path, who can call it, request, response, errors. If something is missing, ask in the ticket before building. |
| Simone → Daniel | An endpoint is missing or wrong | A *Backend task* ticket: the screen that needs it, the data it needs, what happens now. Pause that part of the UI. |
| Simone → Ivan | The PR to `dev` is opened (creates the QA ticket) | "What Ivan should test": the page address, the role to sign in with, steps, expected result, states covered, and what was **not** tested. Add screenshots. |
| Ivan → Simone | A test fails | A *QA defect* ticket. Fix it on `fe/<ticket>-<name>` and open a new PR to `dev`. |

## Subagents (Claude Code)

| Agent | Model | Job | Skills, in order |
|---|---|---|---|
| `simone-ui-builder` | Sonnet | Builds pages and components | Pipeline steps 1 to 6 |
| `simone-ui-reviewer` | Opus | Read-only review before the PR | Pipeline steps 7 and 8 |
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
