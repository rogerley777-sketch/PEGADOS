#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker Engine is required on the PEGADOS-owned server." >&2
  exit 1
fi
if ! docker compose version >/dev/null 2>&1; then
  echo "Docker Compose plugin is required." >&2
  exit 1
fi

if [[ ! -f .env ]]; then
  umask 077
  printf 'PEGADOS_CORE_READ_TOKEN=%s\nPEGADOS_CONTROL_ADMIN_TOKEN=%s\n' \
    "$(openssl rand -hex 32)" "$(openssl rand -hex 32)" > .env
  chmod 600 .env
  echo "Created two private PEGADOS credentials in deploy/.env (values not displayed)."
else
  echo "Existing private credentials retained."
fi

mkdir -p data
if [[ "$(id -u)" -eq 0 ]]; then
  chown 10001:10001 data
fi
chmod 750 data

docker compose -f compose.yaml up -d --build
echo "PEGADOS CORE service started. Local health check:"
curl --fail --silent http://127.0.0.1:8787/health
echo
echo "Keep deploy/.env private. CORE read token is PEGADOS_CORE_READ_TOKEN."
echo "CONTROL admin token is PEGADOS_CONTROL_ADMIN_TOKEN."
echo "Publish remote access only through PEGADOS-managed HTTPS/TLS."
