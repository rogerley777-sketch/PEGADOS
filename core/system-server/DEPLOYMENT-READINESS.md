# PEGADOS CORE — deployment readiness

## Current status

The Android client and the private API source are implemented, but no VPS, DNS zone, TLS endpoint, or production server has been provisioned. Do not enter a real token in the Android app until the server endpoint is independently verified.

## Required infrastructure

- VPS under PEGADOS operational control (the previously discussed Hostinger KVM 2 plan was a proposal, not a purchase).
- Ubuntu LTS, SSH key access, firewall and automatic security updates.
- A domain or subdomain controlled by PEGADOS, with DNS A/AAAA records pointing to the VPS.
- Caddy (or an equivalent managed HTTPS reverse proxy) with a valid public TLS certificate.
- Persistent local disk for SQLite and backups.

## Safe network layout

- Keep PEGADOS CORE API bound to 127.0.0.1:8787.
- Expose only SSH and HTTPS (443; 80 only for ACME certificate issuance/redirect) through the host firewall.
- Never expose 8787 directly to the public Internet.
- Use Caddyfile.example after replacing core.example.com with the verified PEGADOS hostname.
- Keep CORE read-only and CONTROL admin tokens separate. Generate both on the VPS, store them in a root-owned environment file with restrictive permissions, and never place either in Git, APKs, screenshots, or chat.

## Provisioning sequence (not executed)

1. Confirm VPS purchase and owner-controlled domain.
2. Provision a clean Ubuntu LTS instance and secure SSH access.
3. Install Python 3, Caddy, and required OS security updates.
4. Create the restricted pegados service account and persistent data directory.
5. Install server.py and pegados-core.service using the exact paths in README.md.
6. Generate two different random secrets locally on the VPS and create /etc/pegados/core.env with mode 0640, root:pegados ownership.
7. Enable the systemd service; verify localhost /health.
8. Configure Caddy with the real domain and verify TLS from an external network.
9. Verify authenticated /v1/core/overview and /v1/core/events using the read-only token from a secure local terminal.
10. Enter the verified HTTPS base URL and read-only token directly into the founder device. Never use the CONTROL admin token in the Android CORE app.
11. Validate all seven domain sources. Keep domains pending until their adapters return authenticated, current evidence.

## Go-live acceptance checks

- systemctl is-active pegados-core returns active.
- curl -fsS http://127.0.0.1:8787/health returns healthy locally.
- HTTPS certificate hostname and chain validate externally.
- Unauthenticated overview returns HTTP 401.
- Read-only token can GET overview/events but cannot POST domain status.
- CONTROL admin token is different and only grants the documented administrative API.
- Database file and backups are on persistent local storage with restrictive permissions.
- A reboot test confirms service startup and persistence.
- Restore test is performed against a separate recovery destination before any production restore.

## Explicit non-actions

This document does not provision a VPS, register a domain, change DNS, create secrets, deploy a service, open firewall ports, or connect production systems. Those actions require a purchased server, verified domain, and explicit owner authorization.
