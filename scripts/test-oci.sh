#!/usr/bin/env bash
# Use a private scratch directory. No cloud login, registry push or running stack required.
set -euo pipefail
repo=$PWD
for script in deploy/oci/*.sh; do bash -n "$script"; done
work=$(mktemp -d)
cd "$work"
printf 'staging@gmail.com\r\nabcdefghijklmnop\r\n' | bash "$repo/deploy/oci/init.sh" staging.example.com
if bash "$repo/deploy/oci/init.sh" staging.example.com </dev/null; then exit 1; fi
grep -qx 'SITE_DOMAIN=staging.example.com' .env.staging
[[ $(grep -cE '^(MYSQL_PASSWORD|MYSQL_ROOT_PASSWORD|RABBITMQ_PASSWORD|JWT_SECRET)=[a-f0-9]{64}$' .env.staging) == 4 ]]
RELEASE=ci docker compose --env-file .env.staging -f "$repo/docker-compose.production.yml" -f "$repo/deploy/oci/staging.yaml" config --format json | python3 -c '
import json, sys
config = json.load(sys.stdin)
services = config["services"]
assert set(services) == {"frontend", "backend", "gateway", "mysql", "redis", "rabbitmq"}
assert all(not s.get("ports") for n, s in services.items() if n != "gateway")
assert {str(p["published"]) for p in services["gateway"]["ports"]} == {"80", "443"}
assert services["backend"]["environment"]["APP_VNPAY_DISABLED"] == "true"
assert all(v["name"].startswith("helishop") for v in config["volumes"].values())
'

# Simulate success, a failed release, and recovery without changing any containers.
export A=$(printf 'a%.0s' {1..40}) B=$(printf 'b%.0s' {1..40})
mkdir -p "releases/$A" "releases/$B" uploads
printf 'photo' > uploads/test.jpg
docker() {
    [[ $1 == compose && $5 == helishop-staging ]] || return 1
    shift 9
    case "$1 $2" in
        'config --quiet'|'build backend') return 0 ;;
        'up -d') echo "$RELEASE" >> activated; [[ $RELEASE != "${FAIL_REF:-}" ]] ;;
        'exec -T')
            case $3 in
                mysql) echo 'test dump' ;;
                backend) tar -C uploads -czf - . ;;
                gateway) return 0 ;;
                *) return 1 ;;
            esac ;;
        *) return 1 ;;
    esac
}
export -f docker
script="$repo/deploy/oci/release.sh"
bash "$script" deploy "$A"
if FAIL_REF="$B" bash "$script" deploy "$B"; then exit 1; fi
[[ $(cat current) == "$A" && $(tail -1 activated) == "$A" && -f paused ]]
[[ $(gzip -dc backups/*/database.sql.gz) == 'test dump' ]]
[[ $(tar -xOzf backups/*/uploads.tgz ./test.jpg) == photo ]]
bash "$script" deploy "$B"
bash "$script" rollback
[[ $(cat current) == "$A" && $(cat previous) == "$B" ]]
echo 'Staging checks passed.'
