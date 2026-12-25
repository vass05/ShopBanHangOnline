#!/usr/bin/env bash
# Run from ~/helishop-staging. Each release directory is a git archive of one commit.
set -euo pipefail
umask 077
root=$PWD
[[ -s .env.staging && -d releases ]] || { echo 'Initialize the staging directory first.' >&2; exit 1; }
exec 9>.release-lock
flock -n 9 || { echo 'Backup or release already in progress.' >&2; exit 1; }

compose() {
    local ref=$1
    shift
    [[ $ref =~ ^[a-f0-9]{40}$ ]] || return 2
    local dir="$root/releases/$ref"
    RELEASE="$ref" docker compose --env-file "$root/.env.staging" -p helishop-staging \
        -f "$dir/docker-compose.production.yml" -f "$dir/deploy/oci/staging.yaml" "$@"
}

backup() {
    local ref=$1 dest
    mkdir -p backups
    dest=$(mktemp -d "backups/$(date -u +%Y%m%d-%H%M%S)-XXXXXXXX")
    compose "$ref" exec -T mysql sh -ec 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -uroot --single-transaction --quick --no-tablespaces --set-gtid-purged=OFF "$MYSQL_DATABASE"' | gzip > "$dest/database.sql.gz"
    compose "$ref" exec -T backend tar -C /app/uploads -czf - . > "$dest/uploads.tgz"
    gzip -t "$dest/database.sql.gz"
    tar -tzf "$dest/uploads.tgz" > /dev/null
    printf '%s\n' "$ref" > "$dest/complete"
    echo "Backup complete in $dest"
}

activate() {
    local ref=$1
    compose "$ref" up -d --no-build --wait --wait-timeout 300 || return 1
    # Also check Nginx routing to Spring, which can change address on recreation.
    for attempt in {1..12}; do
        if compose "$ref" exec -T gateway wget -qO /dev/null http://frontend/api/v1/categories/tree; then
            return 0
        fi
        sleep 3
    done
    return 1
}

current=
if [[ -f current ]]; then current=$(cat current); fi
case ${1:-} in
    backup) backup "${current:?No deployed release}"; exit ;;
    rollback)
        target=$(cat previous)
        touch paused
        ;;
    deploy) target=${2:?Missing commit ID} ;;
    *) echo 'Expected deploy COMMIT, backup, or rollback.' >&2; exit 2 ;;
esac
[[ $target =~ ^[a-f0-9]{40}$ && -d releases/$target ]] || exit 2
if [[ ${AUTO_UPDATE:-0} == 1 && ( -e paused || $current == "$target" ) ]]; then exit 0; fi
compose "$target" config --quiet
if [[ $1 == deploy ]]; then compose "$target" build backend frontend; fi
if [[ -n $current && $current != "$target" ]]; then backup "$current"; fi
if ! activate "$target"; then
    touch paused
    echo 'Staging health check failed. Automatic updates paused.' >&2
    if [[ -n $current && $current != "$target" ]]; then
        echo "Returning to $current. Database schema is not rolled back." >&2
        activate "$current" || { echo 'Manual recovery required.' >&2; exit 1; }
    fi
    exit 1
fi
if [[ -n $current && $current != "$target" ]]; then
    printf '%s\n' "$current" > previous.new
    mv previous.new previous
fi
printf '%s\n' "$target" > current.new
mv current.new current
echo "Staging ready at commit $target"
