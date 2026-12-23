# Project Status

Status recorded: 2026-12-23 (after final lab verification, atomic commits, and push to `origin/main`).

## Current model (authoritative)

Nexa Services is a deliberately vulnerable, self-contained Docker Compose training lab.
- Standard startup: `docker compose up --build`
- No local Java/Maven/Node/Postgres required for the standard path
- No `APP_MODE` / no secure-vulnerable toggle
- Localhost-only published ports by default (app + Mailpit UI)
- Postgres and Mailpit SMTP internal-only
- Synthetic seed data loads automatically on fresh deployment

## Implementation status

The implementation is committed and pushed. `main` tracks `origin/main` with a clean working tree, organized as 12 atomic commits authored/committed by `lawal gbolahan <lawalgbolahan042@gmail.com>`.

### What is present

#### Platform/lab
- Docker Compose stack for nginx, backend, postgres, mailpit
- Localhost-bound published ports for app (`http://localhost:8080`) and Mailpit UI (`http://localhost:8025`)
- Flyway schema migrations plus synthetic seed data loading
- Synthetic demo accounts/docs for lab operation

#### Backend
- Session + cookie CSRF auth, RBAC, validation, error handling, audit logging
- Always-vulnerable training services (no mode switching):
  - `VulnerableDocumentService` — bounded path traversal via controlled document query-parameter route
  - `VulnerableInvoiceService` — IDOR on invoice detail + bounded SQL injection in invoice search
  - `VulnerablePasswordResetService` — reusable reset tokens scoped to the exact configured synthetic lab accounts
- Password-reset rate limiting wired via in-memory Bucket4j interceptor with configurable `app.rate-limit.*` properties
- Raw reset tokens are never returned in API responses or ordinary logs; the Mailpit email link is the only delivery channel

#### Frontend
- Authenticated React/TypeScript application with explicit role routes and role-aware sidebar
- Customer, support-agent, and admin workspace pages with related services
- Shared API 401/403 messaging and CSRF bootstrap through `GET /api/v1/health`

### Verification completed

- Backend: `mvn test` passed (85 tests, 0 failures, 0 errors)
- Frontend: `npm run lint`, `npm run type-check`, `npm test` (20 passed), `npm run build` all passed
- Deployment: `docker compose down -v --remove-orphans` followed by `docker compose up --build -d --wait` brought all four services to healthy with localhost-only ports
- End-to-end on host: login, invoice/documents/tickets flows, password reset via Mailpit including token reuse, password restore, and data persistence across restart
- Scenario behavior and tests are covered by integration tests in `backend/src/test/java/com/nexaservices/`

## Known gaps / cautions

- The lab is intentionally vulnerable; do not use real credentials or production data.
- Root helper scripts `run-phase1-builds-with-paths.ps1`, `run-phase1-builds.bat`, and `verify-tools.bat` are legacy phase-1 artifacts and not part of the supported workflow.
- No CI workflow or pre-commit configuration exists; run the verification commands manually.

## Documentation alignment notes

- Removed dual-mode (`APP_MODE` / secure-vulnerable switching) instructions from primary docs.
- Standardized quick start to Docker Compose with localhost-only ports.
- Added/updated instructor deployment/demo docs and `AGENTS.md` contributor guidance.
- Rewrote vulnerability/API/DB docs to match the lab model and safety boundaries.
- Marked stale planning docs as superseded where they conflicted with the current model.

## Ongoing workflow

Use the checks in [DEPLOYMENT.md](DEPLOYMENT.md) and `AGENTS.md` after changes:
- Backend: `cd backend && mvn test`
- Frontend: `cd frontend && npm run lint && npm run type-check && npm test && npm run build`
- Lab: `docker compose up --build` and smoke-test login, invoices, documents, tickets, password reset/Mailpit
