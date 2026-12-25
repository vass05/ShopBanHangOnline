#!/usr/bin/env bash
# Keep the user's existing crontab.
set -euo pipefail
umask 077
cd "$HOME/helishop-staging"
[[ -s current && -s .env.staging ]] || exit 1
tmp=$(mktemp)
trap 'rm -f -- "$tmp"' EXIT
if ! LC_ALL=C crontab -l > "$tmp" 2>&1; then
    grep -q '^no crontab for ' "$tmp" || { cat "$tmp" >&2; exit 1; }
    : > "$tmp"
fi
if grep -Fq '# helishop-staging' "$tmp"; then echo 'Already scheduled.'; exit 0; fi
cat >> "$tmp" <<'JOBS'

# helishop-staging
17 3 * * * cd "$HOME/helishop-staging" && bash "releases/$(cat current)/deploy/oci/release.sh" backup >> backup.log 2>&1
*/15 * * * * cd "$HOME/helishop-staging" && bash "releases/$(cat current)/deploy/oci/update.sh" >> update.log 2>&1
JOBS
crontab "$tmp"
