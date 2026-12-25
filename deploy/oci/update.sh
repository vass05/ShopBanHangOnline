#!/usr/bin/env bash
# Run as ubuntu in ~/helishop-staging. No inbound CI access or GitHub token required.
set -euo pipefail
umask 077
[[ -s current && ! -e paused ]] || exit 0
exec 8>.poll-lock
flock -n 8 || exit 0
repo=vass05/ShopBanHangOnline
url="https://api.github.com/repos/$repo/actions/workflows/integration.yml/runs?branch=main&event=push&per_page=1"
ref=$(curl -fsS --max-time 25 "$url" | python3 -c '
import json, sys
runs = json.load(sys.stdin)["workflow_runs"]
if runs:
    r = runs[0]
    if r["status"] == "completed" and r["conclusion"] == "success" and r["head_branch"] == "main" and r["event"] == "push":
        print(r["head_sha"])
')
[[ $ref =~ ^[0-9a-f]{40}$ && $ref != "$(cat current)" ]] || exit 0
# Fetch only current main and refuse stale CI results.
[[ -d source.git ]] || git init --bare --quiet source.git
GIT_TERMINAL_PROMPT=0 git --git-dir=source.git fetch --quiet --depth=1 "https://github.com/$repo.git" refs/heads/main
[[ $(git --git-dir=source.git rev-parse FETCH_HEAD) == "$ref" ]] || exit 0
if [[ ! -d releases/$ref ]]; then
    work=$(mktemp -d releases/incoming.XXXXXXXX)
    git --git-dir=source.git archive "$ref" backend frontend deploy/oci docker-compose.production.yml | tar -xf - -C "$work"
    mv -T "$work" "releases/$ref"
fi
export AUTO_UPDATE=1
bash "releases/$(cat current)/deploy/oci/release.sh" deploy "$ref"
