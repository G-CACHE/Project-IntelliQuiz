#!/usr/bin/env bash
# Who am I, what is assigned to me, and am I about to collide with a teammate?
#   bash team/check.sh           on your machine
#   bash team/check.sh --pr 12   used by GitHub Actions for a PR comment
set -u
cd "$(git rev-parse --show-toplevel)" || exit 1

role_of() {
  case "$1" in
    reyes-simonejake|"Simone Reyes") echo "simone" ;;
    danielvictorioso|victorioso-daniel|"Daniel Victorioso") echo "daniel" ;;
    delumen-ivan|"Ivan Delumen") echo "ivan" ;;
    *) echo "unknown" ;;
  esac
}

owner_of() {
  case "$1" in
    backend/src/test/*|*/__tests__/*|*.test.ts|*.test.tsx|database/test_*) echo "tests" ;;
    frontend/*) echo "simone" ;;
    backend/*|database/*|script/*|IntelliQuizzPackage/*|docker*|rebuild_*) echo "daniel" ;;
    *) echo "shared" ;;
  esac
}

outside_area() { # role, files on stdin
  while IFS= read -r f; do
    [ -z "$f" ] && continue
    o=$(owner_of "$f")
    case "$o" in tests|shared|"$1") ;; *) echo "- \`$f\` belongs to $o" ;; esac
  done
}

# Every file in a PR, with old names of renamed files. "gh pr view" stops at 100.
pr_files() {
  gh api --paginate "repos/{owner}/{repo}/pulls/$1/files?per_page=100" \
    --jq '.[] | .filename, (.previous_filename // empty)' 2>/dev/null
}

overlaps() { # file with my paths, PR number to skip. Fails if GitHub cannot be read.
  local prs files
  prs=$(gh pr list --state open --base dev --limit 50 --json number,author \
    --jq '.[] | "\(.number) \(.author.login)"' 2>/dev/null) || return 1
  while read -r n who; do
    [ -z "$n" ] || [ "$n" = "$2" ] && continue
    files=$(pr_files "$n") || return 1
    while IFS= read -r path; do
      [ -n "$path" ] && grep -qxF -- "$path" "$1" && echo "- \`$path\` is also changed in #$n by $who"
    done <<< "$files"
  done <<< "$prs"
  return 0
}

mine=$(mktemp); trap 'rm -f "$mine"' EXIT

if [ "${1:-}" = "--pr" ]; then
  pr_files "$2" > "$mine" || exit 1
  role=$(role_of "$(gh pr view "$2" --json author --jq .author.login)")
  out=$(outside_area "$role" < "$mine"); same=$(overlaps "$mine" "$2") || exit 1
  echo "### Conflict check"
  if [ "$role" = unknown ]; then echo "The author is not on the team list, so file ownership was not checked."
  elif [ -n "$out" ]; then echo "**Files outside the author's area.** Ask the owner to review:"; echo "$out"
  else echo "All files are in the author's own or shared areas."; fi
  echo
  if [ -n "$same" ]; then echo "**Also being changed in another open PR.** Agree who merges first:"; echo "$same"
  else echo "No other open PR touches the same files."; fi
  exit 0
fi

login=$(gh api user --jq .login 2>/dev/null); online=1
[ -z "$login" ] && { online=0; login=$(git config user.name); }
role=$(role_of "$login")
case "$role" in
  simone) echo "You are Simone, frontend engineer.  Guide: team/simone-frontend/ROLE.md" ;;
  daniel) echo "You are Daniel, backend engineer.  Guide: team/daniel-backend/ROLE.md" ;;
  ivan)   echo "You are Ivan, QA engineer.  Guide: team/ivan-qa/ROLE.md" ;;
  *)      echo "Not recognised: '$login'. Are you Simone, Daniel or Ivan?" ;;
esac

branch=$(git branch --show-current); echo "Branch: ${branch:-detached}"
case "$branch" in main|dev) echo "WARNING: do not work on '$branch'. Create your own branch from dev." ;; esac
# Stop waiting after 20 seconds, so a bad connection does not freeze the check.
git fetch -q origin 2>/dev/null & fetch=$!
for _ in $(seq 20); do kill -0 "$fetch" 2>/dev/null || break; sleep 1; done
if kill "$fetch" 2>/dev/null || ! wait "$fetch" 2>/dev/null; then
  echo "Could not update from GitHub; results may be old."
fi
base=origin/dev
case "$branch" in qa/*) base=origin/main ;; esac
echo "Commits on origin/dev that you do not have yet: $(git rev-list --count HEAD..origin/dev 2>/dev/null || echo '?')"

{ git diff --name-only "$base...HEAD"; git diff --name-only HEAD; git ls-files --others --exclude-standard; } 2>/dev/null | sort -u > "$mine"
if [ "$role" != unknown ] && [ "$role" != ivan ]; then
  out=$(outside_area "$role" < "$mine")
  [ -n "$out" ] && { echo; echo "Outside your area:"; echo "$out"; }
elif [ "$role" = ivan ]; then
  out=$({ git diff --name-only HEAD; git ls-files --others --exclude-standard; } | sort -u | outside_area ivan)
  [ -n "$out" ] && { echo; echo "Application code you changed (open a defect ticket instead):"; echo "$out"; }
fi

if [ "$online" = 1 ]; then
  echo; echo "Your open tickets:"
  t=$(gh issue list --assignee @me --state open --json number,title --jq '.[] | "- #\(.number) \(.title)"' 2>/dev/null) || t="(could not load)"
  echo "${t:-none}"
  me=$(gh pr list --head "$branch" --state open --json number --jq '.[0].number // 0' 2>/dev/null)
  echo
  if ! same=$(overlaps "$mine" "${me:-0}"); then echo "Overlaps were NOT checked: could not load open PRs."
  elif [ -n "$same" ]; then echo "STOP, a teammate is changing the same files:"; echo "$same"
  else echo "No overlap found with open PRs."; fi
else
  echo; echo "GitHub CLI is not signed in or not reachable, so tickets and overlaps were NOT checked."
fi
