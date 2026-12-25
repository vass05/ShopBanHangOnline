#!/usr/bin/env bash
# Run once in the staging directory. Only the two Gmail settings arrive on stdin.
set -euo pipefail
umask 077
domain=${1:?Specify a DNS name}
[[ $domain =~ ^([a-z0-9][a-z0-9-]*[.])+[a-z]{2,63}$ ]] || exit 2
[[ ! -e .env.staging ]] || { echo 'Existing credentials retained.' >&2; exit 1; }
IFS= read -r email
IFS= read -r password
email=${email%$'\r'}
password=${password%$'\r'}
[[ $email =~ ^[A-Za-z0-9.]+@gmail\.com$ && $password =~ ^[A-Za-z0-9]{16}$ ]] || { echo 'Invalid SMTP settings.' >&2; exit 2; }
tmp=$(mktemp .env.staging.XXXXXXXX)
trap 'rm -f -- "$tmp"' EXIT
cat > "$tmp" <<EOF
SITE_DOMAIN=$domain
COMPOSE_PROJECT_NAME=helishop-staging
CONTAINER_PREFIX=helishop_staging
MYSQL_VOLUME_NAME=helishop_staging_mysql
REDIS_VOLUME_NAME=helishop_staging_redis
RABBITMQ_VOLUME_NAME=helishop_staging_rabbitmq
UPLOADS_VOLUME_NAME=helishop_staging_uploads
MYSQL_DATABASE=helishop_staging
MYSQL_USER=helishop
RABBITMQ_USER=helishop
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=$email
SMTP_PASSWORD=$password
SMTP_AUTH=true
SMTP_STARTTLS=true
VNP_DISABLED=true
EOF
for name in MYSQL_PASSWORD MYSQL_ROOT_PASSWORD RABBITMQ_PASSWORD JWT_SECRET; do
    value=$(openssl rand -hex 32)
    printf '%s=%s\n' "$name" "$value" >> "$tmp"
done
ln "$tmp" .env.staging
echo 'Created private staging configuration.'
