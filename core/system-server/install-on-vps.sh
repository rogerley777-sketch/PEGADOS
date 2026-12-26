#!/usr/bin/env bash
set -Eeuo pipefail

# Run only on the PEGADOS-owned Ubuntu VPS after DNS and Caddy are prepared.
# This script installs the API locally and configures Caddy for the supplied hostname.
if [[ "$(id -u)" -ne 0 ]]; then
  echo "Run as root: sudo bash install-on-vps.sh core.your-owned-domain.tld" >&2
  exit 1
fi
DOMAIN="${1:-}"
if [[ -z "$DOMAIN" ]] || [[ ! "$DOMAIN" =~ ^[A-Za-z0-9.-]+\.[A-Za-z]{2,}$ ]]; then
  echo "Usage: $0 <verified-PEGADOS-domain>" >&2
  exit 2
fi
if [[ ! -f "$(dirname "$0")/server.py" || ! -f "$(dirname "$0")/pegados-core.service" ]]; then
  echo "Run this script from the checked-out core/system-server directory." >&2
  exit 3
fi
if ! command -v systemctl >/dev/null || ! command -v python3 >/dev/null; then
  echo "Ubuntu/systemd and Python 3 are required." >&2
  exit 4
fi
if ! command -v caddy >/dev/null; then
  echo "Caddy must be installed and available in PATH before continuing." >&2
  exit 5
fi
if getent hosts "$DOMAIN" >/dev/null 2>&1; then
  echo "DNS resolves for $DOMAIN."
else
  echo "DNS does not currently resolve $DOMAIN. Configure its A/AAAA record before running." >&2
  exit 6
fi

BASE="$(cd "$(dirname "$0")" && pwd)"
if ! id pegados >/dev/null 2>&1; then
  useradd --system --user-group --home /opt/pegados --shell /usr/sbin/nologin pegados
fi
install -d -o root -g root -m 0755 /opt/pegados
install -d -o pegados -g pegados -m 0750 /opt/pegados/core-system/server
install -d -o pegados -g pegados -m 0750 /opt/pegados/core-system/server/data
install -d -o pegados -g pegados -m 0750 /opt/pegados/core-system/server/backups
install -d -o root -g pegados -m 0750 /etc/pegados

install -o pegados -g pegados -m 0750 "$BASE/server.py" /opt/pegados/core-system/server/server.py
install -o pegados -g pegados -m 0750 "$BASE/backup.py" /opt/pegados/core-system/server/backup.py
install -o root -g root -m 0644 "$BASE/pegados-core-backup.service" /etc/systemd/system/pegados-core-backup.service
install -o root -g root -m 0644 "$BASE/pegados-core-backup.timer" /etc/systemd/system/pegados-core-backup.timer
install -o root -g root -m 0644 "$BASE/pegados-core.service" /etc/systemd/system/pegados-core.service
install -d -o root -g pegados -m 0750 /etc/pegados

if [[ ! -f /etc/pegados/core.env ]]; then
  READ_TOKEN="$(python3 -c 'import secrets; print(secrets.token_hex(48))')"
  ADMIN_TOKEN="$(python3 -c 'import secrets; print(secrets.token_hex(48))')"
  umask 027
  cat > /etc/pegados/core.env <<EOF
PEGADOS_CORE_READ_TOKEN=$READ_TOKEN
PEGADOS_CONTROL_ADMIN_TOKEN=$ADMIN_TOKEN
PEGADOS_CORE_BIND=127.0.0.1
PEGADOS_CORE_PORT=8787
PEGADOS_CORE_DB=/opt/pegados/core-system/server/data/core.db
PEGADOS_CORE_MAX_CONCURRENT_REQUESTS=64
EOF
  chown root:pegados /etc/pegados/core.env
  chmod 0640 /etc/pegados/core.env
  unset READ_TOKEN ADMIN_TOKEN
else
  echo "Existing /etc/pegados/core.env preserved; no secrets replaced."
fi

install -d -o root -g root -m 0755 /etc/caddy/Caddyfile.d
cat > /etc/caddy/Caddyfile.d/pegados-core.caddy <<EOF
$DOMAIN {
    encode zstd gzip
    reverse_proxy 127.0.0.1:8787
    header {
        Strict-Transport-Security "max-age=31536000; includeSubDomains"
        X-Content-Type-Options "nosniff"
        Referrer-Policy "no-referrer"
        -Server
    }
}
EOF

if ! grep -q 'import /etc/caddy/Caddyfile.d/*.caddy' /etc/caddy/Caddyfile 2>/dev/null; then
  echo 'import /etc/caddy/Caddyfile.d/*.caddy' >> /etc/caddy/Caddyfile
fi
caddy validate --config /etc/caddy/Caddyfile
systemctl daemon-reload
systemctl enable --now pegados-core
systemctl enable --now pegados-core-backup.timer
systemctl reload caddy
sleep 2
curl --fail --silent --show-error http://127.0.0.1:8787/health
printf '\nPEGADOS CORE API installed locally. Verify HTTPS and authentication externally before entering the read token in Android.\n'
printf 'Hostname: https://%s\n' "$DOMAIN"
printf 'Read token is stored only in /etc/pegados/core.env. Retrieve it locally as root; never paste it into chat or Git.\n'
