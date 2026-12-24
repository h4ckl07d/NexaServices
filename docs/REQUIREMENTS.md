# Requirements

## Purpose

Nexa Services is a fictional small-business management platform built as a **deliberately vulnerable, self-contained Docker Compose cybersecurity training lab**. It provides an authorized target for practicing web-application security testing and professional reporting.

## Deployment and operation requirements

- The primary supported startup path is:
  ```bash
  git clone <repository-url>
  cd nexa-services
  docker compose up --build
  ```
- The lab must not require local Java, Maven, Node.js, or PostgreSQL installation for the standard path.
- The stack must be self-contained and run with Docker Compose.
- Published services bind to localhost only by default:
  - App: `http://localhost:8080` (`NGINX_HOST_PORT`)
  - Mailpit UI: `http://localhost:8025` (`MAILPIT_UI_PORT`)
- PostgreSQL and Mailpit SMTP are internal-only.
- Fresh deployments automatically load schema migrations and synthetic seed data.
- Synthetic demo credentials are documented for local-lab use only.

## Product requirements

The application provides realistic workflows:

- Customer registration, login/logout, profile management
- Customer invoices (list/search/detail)
- Customer documents (list/download/upload/delete)
- Support tickets and messaging (customer/support agent/admin workflows)
- Admin dashboard, user management, ticket oversight, and audit visibility

## Security/training requirements

- The application always runs the vulnerable training implementations (no `APP_MODE`, no secure/vulnerable switching, no activation endpoint/UI).
- Exactly four intentional weakness categories are in scope:
  1. Path traversal in document retrieval via controlled query-parameter download route (files readable by the backend process inside the container)
  2. Broken access control / IDOR in customer invoice detail
  3. Bounded SQL injection in customer invoice search
  4. Reusable password-reset tokens for exact synthetic lab accounts via Mailpit
- Raw reset tokens must never appear in API responses or ordinary application logs.
- Safety boundaries remain: synthetic data only, localhost-bound published ports, internal DB/SMTP, no real external integrations, and the V1 file read stays inside the backend container under the non-root process permissions.
- Non-weakened controls remain: authentication, server-side sessions, HTTP-only cookies, CSRF protection, RBAC where not intentionally weakened, input validation, centralized exception handling, and audit logging.

## Documentation requirements

- README must be student-friendly for Docker quick start and clearly warn that the app is deliberately vulnerable.
- Instructor-only docs must cover reset/operation/evidence/safety and avoid unnecessary exploit payloads.
- API docs must be neutral contract documentation (no attack hints).
- DB docs must describe automatic seeding, idempotency, synthetic accounts, and reset.

## Out of scope / non-goals

- Production deployment hardening.
- Real email/SMS/payment integrations.
- Real customer data.
- Public internet exposure.
