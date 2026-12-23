# Nexa Services

**Nexa Services** is a fictional small-business management platform built as a deliberately vulnerable, self-contained Docker Compose cybersecurity training lab. It provides a realistic SaaS-style target for authorized web-application penetration testing practice, including customer registration, authentication, profile management, invoices, documents, support tickets, and administrative workflows.

> **Educational use only. This application is deliberately vulnerable. Never expose it to the public internet or connect it to real systems or data.**

## Quick start

The primary path requires only Git and Docker Desktop (with Docker Compose). No local Java, Maven, Node.js, or PostgreSQL installation is required.

```bash
git clone <repository-url>
cd nexa-services
docker compose up --build
```

## Architecture

The stack runs as a self-contained Docker Compose lab:

- **frontend (Nginx)** serves the built React application and proxies `/api/v1/*` to the backend. It is the only student-facing service.
- **backend** runs the Spring Boot API on the internal Docker network.
- **postgres** stores application data on an internal Docker network with a persistent named volume.
- **mailpit** captures outbound lab email on the internal SMTP port; its web UI is bound to localhost for lab use.

All services communicate on a private Docker bridge network. Published ports bind to localhost only. PostgreSQL and Mailpit SMTP are internal-only.

## URLs and Mailpit

- **Application:** http://localhost:8080 (configurable via `NGINX_HOST_PORT`)
- **Mailpit UI:** http://localhost:8025 (configurable via `MAILPIT_UI_PORT`)
- **Backend health:** http://localhost:8080/api/v1/health

Mailpit is the lab email inbox. Password-reset messages for synthetic accounts are delivered there; no real email is sent.

## Demo accounts

A fresh deployment seeds synthetic customers, support agents, an administrator, invoices, documents, and tickets/messages automatically. See [docs/DEMO_ACCOUNTS.md](docs/DEMO_ACCOUNTS.md) for the local-lab-only credentials.

## Modules

- **Auth/profile:** registration, login/logout, sessions, password reset, and profile management
- **Invoices:** customer and admin invoice views and search
- **Documents:** metadata, upload, download, and deletion
- **Support tickets:** customer, support-agent, and admin ticket workflows
- **Admin:** dashboard, user management, ticket oversight, and audit log access

## Intentional training weaknesses

The lab always runs vulnerable training implementations; there is no mode switch or instructor activation step. It includes exactly four intentional weakness categories for authorized practice:

1. **Path traversal** in document retrieval via a controlled query-parameter download route
2. **Broken access control / IDOR** in customer invoice detail access
3. **Bounded SQL injection** in customer invoice search
4. **Reusable password-reset tokens** for exact synthetic lab accounts, retrievable via Mailpit

Detailed scenario descriptions and evidence guidance are instructor-only: [docs/VULNERABILITY_SCENARIOS.md](docs/VULNERABILITY_SCENARIOS.md) and [docs/INSTRUCTOR_GUIDE.md](docs/INSTRUCTOR_GUIDE.md). See [docs/SECURITY_DESIGN.md](docs/SECURITY_DESIGN.md) for the security model and boundaries.

## Safety boundaries

- Raw password-reset tokens are never returned in API responses or written to ordinary application logs; the Mailpit email link is the lab delivery channel for synthetic reset tokens.
- Authentication, server-side sessions, HTTP-only cookies, CSRF protection, role-based access control where not intentionally weakened, input validation, centralized exception handling, and audit logging remain in place.
- Password-reset endpoints are rate-limited by an in-memory Bucket4j interceptor with configurable `app.rate-limit.*` properties; see `backend/src/test/java/com/nexaservices/ratelimit/PasswordResetRateLimitIntegrationTest.java`.
- The lab is intended for isolated local use. Use only synthetic data and credentials.

## Troubleshooting

### Port already in use

If `8080` or `8025` is already used on your machine, set a different host port before starting:

```bash
NGINX_HOST_PORT=8081 MAILPIT_UI_PORT=8026 APP_BASE_URL=http://localhost:8081 docker compose up --build
```

On PowerShell:

```powershell
$env:NGINX_HOST_PORT='8081'; $env:MAILPIT_UI_PORT='8026'; $env:APP_BASE_URL='http://localhost:8081'; docker compose up --build
```

`APP_BASE_URL` and `APP_CORS_ALLOWED_ORIGINS` are derived from `NGINX_HOST_PORT` automatically. Override `APP_CORS_ALLOWED_ORIGINS` only if you access the app through an additional hostname.

### Backend or database startup issues

Check service logs:

```bash
docker compose logs -f backend postgres frontend mailpit
```

If the database was partially initialized with incompatible data, use the clean reset command below.

### Mailpit UI loads but no email appears

Trigger a password-reset request for a synthetic lab account and refresh the Mailpit inbox. Mailpit only captures email sent by this local lab stack.

## Shutdown and cleanup

Stop containers:

```bash
docker compose down
```

Stop containers and remove lab volumes/data:

```bash
docker compose down -v
```

Use `docker compose down -v` to return to a clean seeded state; the next `docker compose up --build` re-applies migrations and the synthetic seed.

## Optional local development (contributors)

The Docker quick start is the supported way to run the lab. Local source development is optional for contributors working on the codebase.

For local development you will need the relevant toolchains (for example JDK/Maven for backend work and Node.js/npm for frontend work) and you should follow the package-specific commands in [AGENTS.md](AGENTS.md). The Vite dev server proxies `/api/v1` to `http://localhost:8080` to keep browser cookies same-origin.

## Documentation

### Product, architecture, and operations

- [docs/SRS.md](docs/SRS.md) - software requirements specification, scope, requirements, and acceptance criteria
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) - runtime topology, backend packages, frontend structure, data flows, and security boundaries
- [docs/DATABASE.md](docs/DATABASE.md) - tables, columns, constraints, indexes, relationships, and synthetic seed data
- [docs/API.md](docs/API.md) - complete endpoint contract with request/response schemas and status codes
- [docs/SECURITY_DESIGN.md](docs/SECURITY_DESIGN.md) - session, CSRF, authorization, file storage, vulnerability, and isolation model
- [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) - Docker Compose deployment, environment variables, readiness, reset, and troubleshooting
- [docs/DATABASE_SCHEMA.md](docs/DATABASE_SCHEMA.md) and [docs/DATABASE_SEED.md](docs/DATABASE_SEED.md) - concise schema and seed overviews
- [docs/PERMISSION_MATRIX.md](docs/PERMISSION_MATRIX.md) - endpoint permissions summary
- [docs/DEMO_ACCOUNTS.md](docs/DEMO_ACCOUNTS.md) - synthetic lab accounts and credentials

### Training and assessment

- [docs/STUDENT_BRIEF.md](docs/STUDENT_BRIEF.md) - student-facing engagement scenario, scope, rules of engagement, objectives, and deliverables
- [docs/REPORT_TEMPLATE.md](docs/REPORT_TEMPLATE.md) - report structure and finding template for student submissions
- [docs/INSTRUCTOR_GUIDE.md](docs/INSTRUCTOR_GUIDE.md) - instructor-only vulnerability register, verification checklist, remediation guidance, and reset procedure
- [docs/VULNERABILITY_SCENARIOS.md](docs/VULNERABILITY_SCENARIOS.md) - instructor-only scenario mapping and safety boundaries
- [docs/PROJECT_STATUS.md](docs/PROJECT_STATUS.md) - current verified project and delivery status

### Verification (contributors)

With local toolchains installed:

```bash
# Backend (from backend/)
mvn test

# Frontend (from frontend/)
npm run lint && npm run type-check && npm test && npm run build
```

The full Docker Compose path does not require local toolchains; use it for lab operation and smoke testing. See [AGENTS.md](AGENTS.md) and [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) for details.

## License

This project is for educational purposes only. Not for production use.
