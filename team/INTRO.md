# Getting started

Do steps 1 and 2 once, then paste your message at the start of a new AI chat. Claude Code reads the rules by itself, but the message also works with other AI tools that can open this repo.

## 1. Everyone

Install Git, Docker Desktop, Java 21, Node 22 or newer and the [GitHub CLI](https://cli.github.com). On Windows, run the commands in Git Bash.

```bash
gh auth login
git switch dev && git pull
bash team/check.sh      # should print your name and role
```

## 2. Your skills

Skills are instructions written by other people. Read what you install.

**Simone**
```bash
npx skills add nextlevelbuilder/ui-ux-pro-max-skill --skill ui-ux-pro-max -g
npx skills add anthropics/skills --skill frontend-design -g
npx skills add giuseppe-trisciuoglio/developer-kit --skill react-patterns -g
npx skills add DeckardGer/tanstack-agent-skills --skill tanstack-query-best-practices -g
npx skills add pbakaus/impeccable --skill impeccable -g
npx skills add dotneet/claude-code-marketplace --skill typescript-react-reviewer -g
npx skills add vercel-labs/agent-skills --skill web-design-guidelines -g
npx skills add agamm/claude-code-owasp --skill owasp-security -g
```

**Daniel**
```bash
npx skills add affaan-m/ecc --skill springboot-patterns springboot-security springboot-verification jpa-patterns api-design -g
npx skills add supabase/agent-skills --skill supabase-postgres-best-practices -g
npx skills add agamm/claude-code-owasp --skill owasp-security -g
```

**Ivan**
```bash
npx skills add github/awesome-copilot --skill java-junit -g
npx skills add affaan-m/ecc --skill springboot-tdd springboot-security -g
npx skills add antfu/skills --skill vitest -g
npx skills add currents-dev/playwright-best-practices-skill --skill playwright-best-practices -g
npx skills add agamm/claude-code-owasp --skill owasp-security -g
```

**Database MCP (optional, Daniel and Ivan).** Read-only access to your local database, for Claude Code:
```bash
claude mcp add postgres -e DATABASE_URI=postgresql://postgres:mysecretpassword@localhost:5434/intelliquiz -- docker run -i --rm -e DATABASE_URI crystaldba/postgres-mcp --access-mode=restricted
```

## 3. Your message

### Simone
> I am Simone (GitHub: reyes-simonejake), the frontend engineer of IntelliQuiz. Read AGENTS.md, team/WORKFLOW.md and team/simone-frontend/ROLE.md, then run `bash team/check.sh`. Only edit `frontend/`. Backend and database work belongs to Daniel, testing and releases to Ivan: draft tickets for them instead of doing it. I am learning React, so explain your approach before coding and point out what I should learn. Start by telling me my role, my open tickets, and any PR that overlaps with my work.

### Daniel
> I am Daniel (GitHub: danielvictorioso), the backend engineer of IntelliQuiz. I own the API, server, database and Docker setup. Read AGENTS.md, team/WORKFLOW.md and team/daniel-backend/ROLE.md, then run `bash team/check.sh`. Never edit `frontend/`: it belongs to Simone. When my change needs UI, document the endpoints in the PR and add the label `needs-frontend`. Ivan tests everything and is the only one who merges to `main`. Start by telling me my role, my open tickets, and any PR that overlaps with my work.

### Ivan
> I am Ivan (GitHub: delumen-ivan), the QA engineer of IntelliQuiz. I test the frontend, backend, database and security, and I am the only one who merges to `main`. Read AGENTS.md, team/WORKFLOW.md and team/ivan-qa/ROLE.md, then run `bash team/check.sh`. Do not fix application code: help me write tests and draft defect tickets for Simone (frontend) or Daniel (backend). I am still learning the backend tools, so guide me step by step through Swagger, Postman, the database and unit tests, and do not let me approve an API change tested only through the UI. Start by telling me my role and which QA tickets are waiting.
