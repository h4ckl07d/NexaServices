# Project Status

Status recorded: 2026-12-21 (documentation refresh for the Docker-lab deployment model).  
Scope: source/docs inspection and local doc updates in this session. No backend/frontend tests were run in this session.

## Current model (authoritative)

Nexa Services is a deliberately vulnerable, self-contained Docker Compose training lab.
- Standard startup: `docker compose up --build`
- No local Java/Maven/Node/Postgres required for the standard path
- No `APP_MODE` / no secure-vulnerable toggle
- Localhost-only published ports by default (app + Mailpit UI)
- Postgres and Mailpit SMTP internal-only
- Synthetic seed data loads automatically on fresh deployment

## Implementation checkpoint (working tree)

The repository contains uncommitted implementation work (not just docs). Based on working tree inspection during this session, notable uncommitted areas include:
- Frontend customer/support/admin workspace pages and related services/routes
- Backend invoice/document/auth/service/controller/supporting code changes
- Docker/Nginx/env/config updates
- Documentation updates (this session)

Because the worktree is active and uncommitted, this status document describes the current model and observed state, not a verified release.

## What is present

### Platform/lab
- Docker Compose stack for nginx, backend, postgres, mailpit
- Localhost-bound published ports for app and Mailpit UI
- Flyway schema migrations plus synthetic seed data loading
- Synthetic demo accounts/docs for lab operation

### Application areas
- Auth/profile/session flows
- Customer invoices/documents/tickets
- Support-agent ticket workflows
- Admin dashboard/users/tickets/audit surfaces
- Intentional training weakness categories documented for instructor use

## Known gaps / cautions

- No fresh automated verification was run in this session.
- Some scenario-specific tests/hardening may still be incomplete or evolving in the working tree.
- Rate limiting is being wired/configured but should not be described as validated unless tests are run.
- Do not claim the four training scenarios behave exactly as intended without executing current tests/manual checks.
- The worktree includes uncommitted code and doc changes; review/commit in coherent slices.

## Documentation alignment notes (this update)

- Removed dual-mode (`APP_MODE` / secure-vulnerable switching) instructions from primary docs.
- Standardized quick start to Docker Compose.
- Added/updated instructor deployment/demo docs.
- Rewrote vulnerability/API/DB docs to match the lab model and safety boundaries.
- Marked stale planning docs as superseded where they conflicted with the current model.

## Recommended next verification (not run)

- Backend: `mvn test` (targeted first, then full)
- Frontend: `npm run lint && npm run type-check && npm test && npm run build`
- Docker: `docker compose up --build` and smoke-test login, invoices, documents, tickets, password reset/Mailpit
