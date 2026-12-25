# Team workflow

| Role | Person | Assign tickets to |
|---|---|---|
| Frontend (and future AI features) | Simone | `@reyes-simonejake` |
| Backend, server, database | Daniel | `@danielvictorioso` |
| QA for frontend, backend, database and security; releases | Ivan | `@delumen-ivan` |

## Branches

| Branch | Purpose | Who merges into it |
|---|---|---|
| `main` | Production. Only tested releases. | **Ivan only** |
| `dev` | Where finished work meets before a release | Author of the PR, once CI is green |
| `be/12-quiz-export` | Daniel's work | – |
| `fe/15-quiz-export-page` | Simone's work | – |
| `qa/v1.1.0` | Ivan's release branch: frozen copy of `dev` plus his tests | – |

The number is the ticket number. Fixes use the same prefix: `fe/21-fix-login-error`.

GitHub enforces the rule for `main`: only Ivan can merge, with one approval from a teammate. This includes admins.

## From idea to production

```mermaid
flowchart LR
  T[Ticket] --> D[Daniel: be/ branch]
  D -->|PR to dev| Q1[QA ticket for Ivan]
  D -->|merged, label needs-frontend| S[Ticket for Simone]
  S --> F[Simone: fe/ branch]
  F -->|PR to dev| Q2[QA ticket for Ivan]
  Q1 --> R[Ivan: qa/ branch + tests]
  Q2 --> R
  R -->|fails| X[Defect ticket to the owner]
  X -->|fix PR to dev| R
  R -->|passes| M[Ivan merges to main and tags the version]
```

1. **Ticket first.** Every change starts from a GitHub issue assigned to its owner. New features need client approval first.
2. **Backend first.** Daniel branches from `dev`, builds the API, and opens a PR to `dev`. The PR lists every endpoint added or changed.
3. **Ticket to Simone.** If the change needs UI, Daniel adds the label `needs-frontend`. When the PR merges, a ticket for Simone is created automatically. If the label was forgotten, add it to the merged PR and the ticket is still created. UI-only work starts at step 4.
4. **Frontend.** Simone branches from the updated `dev`, builds the UI, and opens a PR to `dev`.
5. **Ticket to Ivan.** Every PR to `dev` automatically creates a QA ticket for Ivan, so he can prepare before it merges.
6. **Testing.** Ivan branches `qa/vX.Y.Z` from `dev`. That freezes what will be released: work merged to `dev` later waits for the next version. He writes the missing tests and completes the QA checklist.
7. **If something fails,** Ivan opens a *QA defect* ticket for the owner, with steps to reproduce. The owner fixes it on a new branch and opens a PR to `dev`. That creates a new QA ticket, and Ivan merges `dev` into his QA branch and tests again.
8. **If everything passes,** Ivan opens the release PR from `qa/vX.Y.Z` to `main`, gets one approval from Simone or Daniel, merges it, tags the version, then merges `main` back into `dev`.

## Avoiding conflicts

- Run `bash team/check.sh` before starting and before opening a PR. It shows your tickets, files outside your area, and open PRs that touch the same files.
- The same check posts a comment on every PR.
- Need a change in someone else's area? Open a ticket for them. Do not edit it yourself.
- Update often: `git fetch && git merge origin/dev`. Keep branches to a few days of work.

## Commit format

`type(area): what changed (#ticket)`, for example `fix(frontend): show error when team code is invalid (#21)`

- **Types:** `feat`, `fix`, `refactor`, `test`, `docs`, `style`, `perf`, `chore`
- **Areas:** `frontend`, `backend`, `db`, `qa`, `ai`, `infra`, `team`

## PR format

- To `dev`, same as a commit: `feat(backend): add quiz export endpoint (#12)`. Use **squash and merge**.
- To `main`: `release: v1.1.0 - quiz export`. Use **merge commit**, so `dev` and `main` stay in step.
- CI checks the title. The template asks for the ticket, target version, changes and proof of testing.

## Versions

`vMAJOR.MINOR.PATCH`. The system as it is before new features is **v1.0.0**.

| Change | Example |
|---|---|
| Only fixes | v1.0.0 → v1.0.1 |
| New feature | v1.0.1 → v1.1.0 |
| Big change that breaks existing use | v1.1.0 → v2.0.0 |

Each PR adds one line under **Unreleased** in [CHANGELOG.md](../CHANGELOG.md). At release Ivan moves those lines under the new version, so the top of that file always shows the latest changes.

## Cleaning up finished work

- Delete a branch as soon as it is merged. The history stays in the PR, changelog and version tag.
- `Closes #12` in a PR does not close the ticket when merging to `dev`, because GitHub only does that for the default branch. The author closes the work ticket after merging; Ivan closes QA tickets after testing.
- CI caches npm and Maven downloads, so repeat runs are faster.

## Releasing (Ivan)

```bash
git fetch && git switch -c qa/v1.1.0 origin/dev
# add tests, finish the checklist, update CHANGELOG.md, push
gh pr create --base main --title "release: v1.1.0 - quiz export"
# after CI is green, Simone or Daniel has approved, and you have merged it:
gh release create v1.1.0 --target main --generate-notes
gh pr create --base dev --head main --title "chore(team): sync main into dev"
```

Merge that last PR with a merge commit, not squash.
