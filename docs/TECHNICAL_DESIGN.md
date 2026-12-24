# Technical Design

## Overview

Nexa Services is a deliberately vulnerable training lab implemented as a Spring Boot backend + React frontend, deployed by Docker Compose behind Nginx.

The design prioritizes:
- realistic SaaS behavior,
- self-contained local deployment,
- intentional training weaknesses with documented lab boundaries,
- clear operational/reset workflow.

## Runtime architecture

### Services (Docker Compose)

- **frontend** (Nginx, published to localhost): serves frontend static assets and proxies `/api/v1/*` to backend.
- **backend** (internal only): Spring Boot API, session auth, business logic, Flyway migrations, synthetic seed loading.
- **postgres** (internal only): persistent relational data store.
- **mailpit** (SMTP internal, UI localhost-bound): captures password-reset emails for synthetic accounts.

### Network and exposure

- Private Docker bridge network.
- Only nginx and Mailpit UI publish localhost host ports.
- Backend and Postgres are not directly reachable from the host.
- Mailpit SMTP is only reachable inside the Docker network.

## Application architecture

### Backend
- Java 25 / Spring Boot application under `backend/`.
- Feature-oriented packages (`auth`, `user`, `invoice`, `document`, `support`, `admin`, `audit`, `config`, `security`, `common`, `exception`).
- Spring MVC REST API under `/api/v1`.
- Spring Security with server-side HTTP sessions.
- CSRF protection for cookie-authenticated state-changing requests.
- Spring Data JPA + Flyway.

### Frontend
- React + TypeScript + Vite SPA under `frontend/`.
- Served by nginx in Docker deployment.
- Uses same-origin `/api/v1` requests (nginx proxy in Docker; Vite proxy in local dev).

## Data and seeding

- Flyway schema migrations are the schema source of truth.
- Base Docker lab loads schema + synthetic seed (`classpath:db/migration,classpath:db/dev-seed`).
- Seed data is synthetic and idempotent.
- Physical synthetic document files are ensured at startup to match seeded document records.
- Reset to baseline is performed by removing volumes: `docker compose down -v`.

## Security model (training lab)

### Always-on training weaknesses
The deployed lab intentionally includes four weakness categories:
1. Path traversal in document retrieval via controlled query-parameter download route (can read files readable by the backend process inside the container).
2. IDOR/broken object-level authorization in customer invoice detail.
3. Bounded SQL injection in customer invoice search.
4. Reusable password-reset token behavior for exact synthetic lab accounts.

### Controls that remain in place
- Authentication and server-side sessions
- HTTP-only session cookies and CSRF protection
- RBAC where not intentionally weakened
- Input validation and centralized error handling
- Audit logging for key actions
- No raw reset token exposure in API responses or ordinary logs
- Synthetic-data-only lab operation

## Deployment/configuration

- Standard startup: `docker compose up --build`
- No local runtime toolchains required for standard path.
- Environment variables configure ports, DB credentials, app base URL, mail sender, and document root.
- No `APP_MODE` configuration exists.

## Observability and operations

- Container logs via Docker Compose.
- Health endpoint used for readiness/bootstrapping checks.
- Full reset via volume removal.

## Current implementation notes

- The implementation is committed and verified; see [PROJECT_STATUS.md](PROJECT_STATUS.md) for the latest recorded verification results.
- Detailed authoritative documentation is maintained in [SRS.md](SRS.md), [ARCHITECTURE.md](ARCHITECTURE.md), [DATABASE.md](DATABASE.md), [API.md](API.md), [SECURITY_DESIGN.md](SECURITY_DESIGN.md), and [DEPLOYMENT.md](DEPLOYMENT.md).
- The active service beans are always the vulnerable training implementations; `VulnerableStrategySelectionTest` verifies this and there is no runtime mode switch.
