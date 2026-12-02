#!/bin/bash
# Promotes one gated candidate run to the approved branch (screenshots-ios or screenshots-android) after a person has
# reviewed it. Verifies that the run is a successful Screenshots run on main for the stated app commit, that its job
# for this platform succeeded, and that the candidate branch holds a gated commit for exactly that run and commit.
# Appends a commit with the candidate's tree to the approved branch; never force-pushes.
# Usage: promote.sh <android|ios> <run id> <app commit SHA>. Needs GH_TOKEN, GITHUB_REPOSITORY and GITHUB_ACTOR.
set -euo pipefail
PLATFORM=$1 RUN=$2 SHA=$3
[[ "$PLATFORM" =~ ^(android|ios)$ ]] || { echo "Platform must be android or ios"; exit 1; }
[[ "$RUN" =~ ^[0-9]+$ ]] || { echo "Run id must be a number"; exit 1; }
[[ "$SHA" =~ ^[0-9a-f]{40}$ ]] || { echo "App commit must be a full 40-character SHA"; exit 1; }
CANDIDATE=screenshots-$PLATFORM-candidate APPROVED=screenshots-$PLATFORM

run=$(gh api "repos/$GITHUB_REPOSITORY/actions/runs/$RUN")
echo "$run" | python3 -c '
import json, sys
r, sha = json.load(sys.stdin), sys.argv[1]
checks = {
    "workflow is Screenshots": r.get("name") == "Screenshots" and r.get("path", "").endswith("screenshots.yml"),
    "run is on main": r.get("head_branch") == "main",
    "run tested the stated commit": r.get("head_sha") == sha,
    "run finished": r.get("status") == "completed",
}
bad = [k for k, ok in checks.items() if not ok]
if bad:
    sys.exit("Not promoted. Failed checks: " + "; ".join(bad))
' "$SHA"
jobs=$(gh api "repos/$GITHUB_REPOSITORY/actions/runs/$RUN/jobs?per_page=50")
echo "$jobs" | python3 -c "
import json, sys
jobs = [j for j in json.load(sys.stdin)['jobs'] if j['name'] == '$PLATFORM']
if not jobs or jobs[-1]['conclusion'] != 'success':
    sys.exit('Not promoted: the $PLATFORM job of run $RUN did not succeed.')
"

REMOTE="${GATE_REMOTE:-https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git}"  # GATE_REMOTE: local repository for test_gate.py
WORK=$(mktemp -d); export GIT_DIR="$WORK/.git"
git init -q "$WORK"
git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git fetch -q "$REMOTE" "refs/heads/$CANDIDATE:refs/remotes/origin/$CANDIDATE" "refs/heads/$APPROVED:refs/remotes/origin/$APPROVED"
FOUND=""
for c in $(git rev-list "refs/remotes/origin/$CANDIDATE"); do
  prov=$(git show "$c:PROVENANCE.md" 2>/dev/null || true)
  if grep -q "^- Workflow run: $RUN (" <<<"$prov" && grep -q "^- App commit: $SHA$" <<<"$prov" && grep -q "^- Gate: passed" <<<"$prov"; then FOUND=$c; break; fi
done
[ -n "$FOUND" ] || { echo "Not promoted: $CANDIDATE has no gated commit for run $RUN and commit $SHA."; exit 1; }
TREE=$(git rev-parse "$FOUND^{tree}")
if [ "$TREE" = "$(git rev-parse "refs/remotes/origin/$APPROVED^{tree}")" ]; then echo "Already approved: nothing to do."; exit 0; fi
COMMIT=$(git commit-tree "$TREE" -p "refs/remotes/origin/$APPROVED" -m "Approve $PLATFORM screenshots for ${SHA::7}, run $RUN

Promoted by $GITHUB_ACTOR after visual review, from candidate $FOUND.
App commit: $SHA
Workflow run: $RUN")
git push "$REMOTE" "$COMMIT:refs/heads/$APPROVED"
echo "Promoted $FOUND to $APPROVED as $COMMIT"
