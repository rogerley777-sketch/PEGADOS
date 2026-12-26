# PEGADOS CORE — Agent architecture

## Scope
This assistant belongs only to the PEGADOS project. It is not a CUPORA service and must not connect to CUPORA systems, repositories, accounts, databases, or data.

## Product objective
Build a project-aware technical assistant for the PEGADOS founder. It should converse, retrieve verified PEGADOS context, explain system state, inspect approved diagnostics, prepare changes, and perform explicitly authorized operations. It must distinguish observed facts, inferences, and unknowns.

## Architecture
1. Conversation/API layer: authenticated requests, session identity, rate limits, request-size limits, and response formatting.
2. Model adapter: provider-neutral interface to a language model. Provider credentials stay server-side in the VPS secret store; never in the Android APK, source tree, logs, or chat.
3. PEGADOS knowledge layer: curated documentation, version history, release metadata, approved repository snapshots, and incident records. Retrieval returns source references and timestamps.
4. Agent orchestrator: bounded context, allowlisted tools, validated tool requests, and limits for steps, tokens, time, and output.
5. Toolbox and policy: explicit tool registry, least-privilege permissions, exact-argument approvals for changes, hard denial for critical/destructive actions, and audit events.
6. Memory: separate short-term conversation context and durable project facts, with provenance, timestamps, retention, and founder-controlled correction/deletion.
7. Observability: request IDs, latency, provider status, tool decisions, errors, and incident history. Never log credentials or secret-bearing prompts.

## Permission model
- READ_ONLY: allowlisted reads may run without approval.
- CHANGE: requires a time-limited founder approval bound to the exact tool and canonical argument digest.
- CRITICAL: blocked by default. No shell, arbitrary SQL, deployment, key handling, destructive filesystem operation, or production migration is exposed to the model.
- The model may propose an action; it cannot grant itself permission.
- Approval never permits an action outside the tool's declared scope.

## Initial milestones
- M0 — safety foundation: tool registry, risk levels, approval binding, audit record, and unit tests. Implemented in agent_runtime.py.
- M1 — verified project knowledge: indexed PEGADOS docs, release/build facts, citations, and freshness indicators.
- M2 — model connection: provider adapter, server-side secret configuration, structured tool calling, quotas, timeout and fallback behavior.
- M3 — founder experience: authenticated chat UI in PEGADOS CORE, conversation history, source/evidence display, and approval screen.
- M4 — diagnostics: read-only health, logs, backup age, disk, TLS, and service checks with real adapters and evidence.
- M5 — controlled operations: narrowly scoped reversible actions after security review and explicit approval.

## Current implementation boundary
M0 is a local Python policy foundation only. It is not connected to an AI model, Android interface, VPS, or live infrastructure. No autonomous operation or live monitoring is claimed. The next milestone is M1, followed by model-provider selection and secure connection.

## Release and deployment rules
Work only on pegados-core-clean-integration. Do not modify main, merge PRs, deploy to production, or change official PEGADOS release signing material as part of this milestone. VPS provisioning and live integration require the founder's explicit authorization.
