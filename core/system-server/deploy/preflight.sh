#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
fail=0
check() { if "$@"; then printf 'OK   %s\n' "$*"; else printf 'FAIL %s\n' "$*"; fail=1; fi; }
check command -v docker
check docker compose version
check command -v openssl
check command -v curl
if [[ ! -f .env ]]; then
  echo "INFO .env not created yet (expected before first installation)"
else
  chmod 600 .env
  read_token="$(sed -n 's/^PEGADOS_CORE_READ_TOKEN=//p' .env | tail -n1)"
  admin_token="$(sed -n 's/^PEGADOS_CONTROL_ADMIN_TOKEN=//p' .env | tail -n1)"
  [[ ${#read_token} -ge 40 ]] || { echo "FAIL CORE read secret too short"; fail=1; }
  [[ ${#admin_token} -ge 40 ]] || { echo "FAIL CONTROL admin secret too short"; fail=1; }
  [[ "$read_token" != "$admin_token" ]] || { echo "FAIL credentials must differ"; fail=1; }
  [[ "$read_token" != REPLACE_* && "$admin_token" != REPLACE_* ]] || { echo "FAIL replace example secrets"; fail=1; }
  unset read_token admin_token
  echo "OK   private credentials length and separation"
fi
if [[ -n "${PEGADOS_DOMAIN:-}" ]]; then
  echo "INFO DNS and TLS will be checked after domain is pointed to this server."
fi
if [[ "$fail" -ne 0 ]]; then exit 1; fi
echo "Preflight checks passed. This does not deploy or prove production readiness."
