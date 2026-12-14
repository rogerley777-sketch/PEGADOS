# PEGADOS CORE — Master State

Last updated: 2026-12-13
Repository: `rogerley777-sketch/PEGADOS`
Working branch: `pegados-master-control-center`
Protected production branch: `reinicio-desde-cero` — do not modify or merge without explicit owner approval.

## Product ownership and architecture

PEGADOS is intended to own its platform technology and backend. Android and iOS are the distribution/runtime platforms; they are not substitutes for PEGADOS-owned services. Do not introduce third-party app/platform dependencies as core business logic. Any unavoidable operating-system interfaces must be isolated behind PEGADOS-owned contracts.

Keep these products distinct:
- **PEGADOS SYSTEM CORE**: underlying technology platform and services.
- **PEGADOS CONTROL**: separate app for supervising the PEGADOS entertainment product.
- **PEGADOS ENTRENAMIENTO**: separate app/lab for validating the technology platform.
- **SYSTEM CORE CONTROL**: founder-only private operations interface for the technology core; distinct from PEGADOS CONTROL.

## Working branch status

All current work stays on `pegados-master-control-center`. No merge to production has been authorized.

### Implemented code / automated checks recorded on this branch

- Local persistence primitives.
- Identity primitives and session lifecycle.
- AES-256-GCM encrypted vault.
- Key ring and vault key rotation / re-encryption.
- Append-only local audit journal with bounded actor/action/result fields.
- Audited session wrapper for issue, validate and revoke events.
- Owner authorization gate requiring configured owner subject and OWNER role.
- Self-tests registered in the backend Gradle verification workflow.

### Last verified GitHub Actions execution

Run ID: `49193038171`
URL: https://github.com/rogerley777-sketch/PEGADOS/actions/runs/49193038171
Head commit: `0a2205e94365b0cf125624e22c4c41b874385a10`
Result: success.
Observed job: `compile_server`, all listed steps completed successfully, including:
1. Compile PEGADOS-owned backend
2. Local persistence
3. Identity primitives
4. Session lifecycle
5. Encrypted vault
6. Key ring
7. Vault key rotation
8. Audit journal
9. Audited session lifecycle
10. Owner authorization
11. Runnable distribution

This is CI/source-level verification only. It does NOT prove production deployment, production authentication, full endpoint protection, external infrastructure availability, formal security certification, or an official signed Android APK.

## Known limitations / unfinished work

- Owner authorization gate exists as a primitive and self-test; it is not yet integrated across every real HTTP route/critical operation.
- Audit journal is a local append-only journal; production-grade tamper resistance, encryption-at-rest, retention, access control, and backup/restore still need implementation and verification.
- The current HTTP server exposes health and manifest routes and reports database/external dependencies as not configured/not connected. Do not represent those services as operational.
- No production credentials, signing keys, owner secrets, or private key material are stored in this document or should be pasted into chat.
- No official signed release is claimed for CORE. Do not call a debug build an official signed APK.
- No production deployment is claimed.

## Required next work (ordered)

1. Inspect all server routes and entry points; create a route inventory.
2. Integrate authentication/session validation and owner authorization at the HTTP boundary, default-deny for protected routes.
3. Audit every authorization allow/deny and security-relevant action without logging tokens, passwords, or secrets.
4. Add integration tests that start the real HTTP server and prove anonymous/non-owner requests are denied and owner requests are allowed for protected operations.
5. Add rate limiting, request-size limits, safe error handling, security headers, and graceful shutdown tests.
6. Design PEGADOS-owned data persistence, backup/restore, key custody and rotation lifecycle.
7. Build observability and alerting from actual measurements, never fabricated metrics.
8. Only after production-grade integration and owner-provided signing configuration, create and verify an official signed release.

## Change discipline

- Update this file after each meaningful implementation or verification.
- Record exact commit SHA, workflow run URL/ID, and observed outcome.
- Never claim a check passed until the GitHub run/job has been inspected.
- Never claim a feature is production-ready based only on a self-test.
- Keep work isolated on `pegados-master-control-center`; preserve official branches and artifacts.
