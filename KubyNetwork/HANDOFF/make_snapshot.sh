#!/usr/bin/env bash
# Schnappschuss eines PRs für handoff_check.py, nur lesend über die GitHub-REST-API (mit Pagination).
# Aufruf: bash make_snapshot.sh <pr-nummer> > snap.json
set -euo pipefail
N="$1"
R="${KUBY_REPO:-luno2110-oss/MCSERVERPACK-DOWNLOAD-REPO}"
T=$(mktemp -d)
gh api "repos/$R/pulls/$N" --jq '{state, merged, labels:[.labels[].name], author:.user.login, head_ref:.head.ref, head_repo:.head.repo.full_name, title, head_sha:.head.sha}' > "$T/pr.json"
gh api --paginate --slurp "repos/$R/pulls/$N/reviews?per_page=100" | jq '[.[][] | {id, author:.user.login, author_type:.user.type, state, commit_id, submitted_at, body}]' > "$T/rev.json"
gh api --paginate --slurp "repos/$R/pulls/$N/comments?per_page=100" | jq '[.[][] | {id, review_id:.pull_request_review_id, author:.user.login, author_type:.user.type, commit_id, in_reply_to_id, path, line, body}]' > "$T/com.json"
jq -s '.[0] + {reviews: .[1], review_comments: .[2]}' "$T/pr.json" "$T/rev.json" "$T/com.json"
rm -rf "$T"
