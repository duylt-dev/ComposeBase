#!/usr/bin/env bash
# Locks main and develop on GitHub: only pull requests with a green gate and a code owner's approval get in.
# Repository admins can bypass it. Run it once per repository; running it again updates the rules.
# Usage: scripts/setup-github.sh <owner/repo>
# Needs the GitHub CLI signed in as an admin of the repository (gh auth login).
set -euo pipefail

[[ $# -eq 1 && "$1" == */* ]] || {
    echo "usage: scripts/setup-github.sh <owner/repo>" >&2
    exit 1
}
REPO="$1"
NAME="Protect main and develop"
ADMIN_ROLE=5

rules() {
    cat <<EOF
{
  "name": "$NAME",
  "target": "branch",
  "enforcement": "active",
  "bypass_actors": [{ "actor_id": $ADMIN_ROLE, "actor_type": "RepositoryRole", "bypass_mode": "always" }],
  "conditions": { "ref_name": { "include": ["refs/heads/main", "refs/heads/develop"], "exclude": [] } },
  "rules": [
    { "type": "deletion" },
    { "type": "non_fast_forward" },
    {
      "type": "pull_request",
      "parameters": {
        "required_approving_review_count": 1,
        "dismiss_stale_reviews_on_push": true,
        "require_code_owner_review": true,
        "require_last_push_approval": true,
        "required_review_thread_resolution": true
      }
    },
    {
      "type": "required_status_checks",
      "parameters": {
        "strict_required_status_checks_policy": true,
        "required_status_checks": [{ "context": "gate" }, { "context": "ui-test" }]
      }
    }
  ]
}
EOF
}

id="$(gh api "repos/$REPO/rulesets" --jq ".[] | select(.name == \"$NAME\") | .id")"
if [[ -n "$id" ]]; then
    rules | gh api --method PUT "repos/$REPO/rulesets/$id" --input - --jq '"Updated: " + ._links.html.href'
else
    rules | gh api --method POST "repos/$REPO/rulesets" --input - --jq '"Created: " + ._links.html.href'
fi
