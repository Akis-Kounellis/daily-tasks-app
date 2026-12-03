#!/bin/bash
# Appends one commit holding exactly the gated captures to a candidate or review branch. Never force-pushes: the new
# commit's parent is the branch's current tip, so earlier captures stay in history, and if the branch moves while this
# runs the push is rejected instead of overwriting anything.
# Usage: publish.sh <platform> <capture folder> <gate report folder> <branch>
# Needs GH_TOKEN, GITHUB_REPOSITORY, GITHUB_SHA and GITHUB_RUN_ID (set by GitHub Actions).
set -euo pipefail
PLATFORM=$1 DIR=$2 REPORT=$3 BRANCH=$4

case "$BRANCH" in
  screenshots-*-candidate|screenshots-*-review) ;;
  *) echo "Refusing to publish to $BRANCH: approved branches change only through the Promote screenshots workflow."; exit 1 ;;
esac
[ -f "$DIR/PROVENANCE.md" ] || { echo "No PROVENANCE.md, so the gate did not pass. Nothing published."; exit 1; }
python3 - "$REPORT/gate-$PLATFORM.json" <<'PY'
import json, os, sys
r = json.load(open(sys.argv[1]))
ok = r.get("pass") is True and r.get("app_commit") == os.environ["GITHUB_SHA"] and str(r.get("run_id")) == os.environ["GITHUB_RUN_ID"]
if not ok:
    sys.exit("The gate report does not show a pass for this commit and run. Nothing published.")
PY

REMOTE="${GATE_REMOTE:-https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git}"  # GATE_REMOTE: local repository for test_gate.py
WORK=$(mktemp -d)
export GIT_DIR="$WORK/.git" GIT_INDEX_FILE="$WORK/index"
git init -q "$WORK"
git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
# No Bash arrays: macOS runners have Bash 3.2, where an empty array is "unbound" under set -u.
PARENT=""
if git fetch -q --depth=1 "$REMOTE" "refs/heads/$BRANCH:refs/remotes/origin/$BRANCH" 2>/dev/null; then
  PARENT=$(git rev-parse "refs/remotes/origin/$BRANCH")
fi
GIT_WORK_TREE="$DIR" git add -A .
TREE=$(git write-tree)
MESSAGE="$PLATFORM screenshots for ${GITHUB_SHA::7}, run $GITHUB_RUN_ID (candidate, not approved)

App commit: $GITHUB_SHA
Workflow run: $GITHUB_RUN_ID (attempt ${GITHUB_RUN_ATTEMPT:-1})
Gate: passed"
if [ -n "$PARENT" ]; then
  COMMIT=$(git commit-tree "$TREE" -p "$PARENT" -m "$MESSAGE")
else
  COMMIT=$(git commit-tree "$TREE" -m "$MESSAGE")  # the branch doesn't exist yet
fi
# No --force and no "+" refspec: a push that isn't a fast-forward is rejected.
git push "$REMOTE" "$COMMIT:refs/heads/$BRANCH"
echo "Published $COMMIT to $BRANCH"
