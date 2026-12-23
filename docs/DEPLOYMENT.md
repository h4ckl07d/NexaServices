# Deployment Guide (Docker Lab)

This document describes the supported deployment and operation of Nexa Services as a self-contained, deliberately vulnerable Docker Compose training lab.

## 1. Deployment model

- Standard startup is a single command: `docker compose up --build`.
- Prerequisites for the standard path: Git and Docker Engine/Desktop with Docker Compose v2. No local Java, Maven, Node.js, or PostgreSQL installation is required.
- The stack is self-contained: Nginx-served React SPA, Spring Boot API, PostgreSQL 16, and Mailpit.
- The application always runs the vulnerable training implementations. There is **no** `APP_MODE`, secure/vulnerable toggle, or instructor activation endpoint.
- Synthetic seed data loads automatically on a fresh deployment.
- Published host ports bind to `127.0.0.1` only. Backend, PostgreSQL, and Mailpit SMTP are internal-only.

## 2. Quick start

```bash
git clone <repository-url>
cd nexa-services
docker compose up --build
```

Default local endpoints:

- Application: <http://localhost:8080> (`NGINX_HOST_PORT`)
- Mailpit UI: <http://localhost:8025> (`MAILPIT_UI_PORT`)
- Health check through Nginx: `http://localhost:8080/api/v1/health`

Optional: copy `.env.example` to `.env` and set a local database password and ports before startup:

```bash
cp .env.example .env
# edit .env for local lab only
docker compose up --build
```

Never commit a `.env` file containing secrets. Use only synthetic data and credentials.

## 3. Services, ports, and network

| Service | Image / build | Role | Host exposure | Internal port |
|---|---|---|---|---|
| `frontend` | Built from `frontend/Dockerfile` (Node 22 build, Nginx 1.27 runtime) | Serves SPA and proxies `/api/v1/*` and `/actuator/*` to backend | `127.0.0.1:${NGINX_HOST_PORT:-8080}:80` | `80` |
| `backend` | Built from `backend/Dockerfile` (Maven build, Eclipse Temurin 25 JRE runtime, non-root `nexaapp`) | Spring Boot API, sessions, migrations, seeding | None (`expose: 8080`) | `8080` |
| `postgres` | `postgres:16-alpine` | Primary database | None (`expose: 5432`) | `5432` |
| `mailpit` | `axllent/mailpit:latest` | SMTP sink + web inbox; SMTP internal-only | UI only: `127.0.0.1:${MAILPIT_UI_PORT:-8025}:8025` | SMTP `1025`, UI `8025` |

Network: `nexa_lab_net` (Docker bridge). It is intentionally not marked `internal: true` because Docker 29 / Docker Desktop can skip host port publishing for containers on internal networks. Isolation comes from localhost-only bindings and not publishing host ports for backend, PostgreSQL, or SMTP.

Nginx configuration (`infra/nginx/nginx.conf`):

- Serves static SPA assets with history fallback to `/index.html`.
- Proxies `/api/v1/` and `/actuator/` to `backend:8080`.
- Forwards `X-Forwarded-For`, `X-Forwarded-Proto`, and `X-XSRF-TOKEN`.
- Adds security headers (`X-Content-Type-Options: nosniff`, `X-Frame-Options: SAMEORIGIN`, `Referrer-Policy: strict-origin-when-cross-origin`) and disables server version tokens.
- Does not cache `index.html`.

## 4. Configuration and environment variables

Primary variables from `docker-compose.yml` / `.env.example`:

| Variable | Default in Compose / app | Purpose |
|---|---|---|
| `NGINX_HOST_PORT` | `8080` | Localhost port published for Nginx/frontend |
| `MAILPIT_UI_PORT` | `8025` | Localhost port published for Mailpit UI |
| `POSTGRES_DB` | `nexadb` | PostgreSQL database name |
| `POSTGRES_USER` | `nexauser` | PostgreSQL user |
| `POSTGRES_PASSWORD` | `changeme` in Compose fallback; `.env.example` placeholder `change-me-in-lab` | Database password; change locally before use |
| `APP_BASE_URL` | `http://localhost:${NGINX_HOST_PORT:-8080}` | Base URL used in password-reset links |
| `APP_CORS_ALLOWED_ORIGINS` | Derived from `NGINX_HOST_PORT`: `http://localhost:<port>,http://127.0.0.1:<port>,http://localhost:5173` | Comma-separated browser origins allowed by Spring Security CORS |

Backend settings configured by Compose:

| Setting | Value / source | Notes |
|---|---|---|
| `SERVER_ADDRESS` | `0.0.0.0` | Needed so Nginx can reach backend inside Docker network; no host port is published |
| `SERVER_SESSION_COOKIE_SECURE` | `false` | Lab uses local Host HTTP; set `true` behind HTTPS |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://postgres:5432/${POSTGRES_DB:-nexadb}` | Internal database hostname |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | `${POSTGRES_USER:-nexauser}` / `${POSTGRES_PASSWORD:-changeme}` | Must match Postgres |
| `SPRING_MAIL_HOST` / `SPRING_MAIL_PORT` | `mailpit` / `1025` | Internal SMTP sink |
| `APP_DOCUMENT_ROOT` | `/app/documents` | Backed by `nexa_documents` volume |
| `SPRING_FLYWAY_LOCATIONS` | `classpath:db/migration,classpath:db/dev-seed` | Applies schema migrations and synthetic seed on startup |

Additional configurable backend properties (application.yml defaults; override only deliberately for a lab adaptation):

| Environment variable | Default | Purpose |
|---|---|---|
| `APP_RESET_TOKEN_EXPIRY_MINUTES` | `15` | Password-reset token expiry minutes |
| `APP_RESET_FROM_ADDRESS` | `noreply@lab.nexaservices.internal` | Password-reset email sender address |
| `APP_RATE_LIMIT_RESET_REQUEST_CAPACITY` | `5` | Reset request capacity per client key |
| `APP_RATE_LIMIT_RESET_REQUEST_REFILL_MINUTES` | `15` | Reset request refill interval |
| `APP_RATE_LIMIT_RESET_CONFIRM_CAPACITY` | `10` | Reset confirm capacity per client key |
| `APP_RATE_LIMIT_RESET_CONFIRM_REFILL_MINUTES` | `60` | Reset confirm refill interval |
| `APP_LAB_DOCUMENT_FIXTURE` | `/tmp/nexa-lab-fixtures/traversal-target.txt` | Synthetic fixture for bounded reference-download scenario; created in backend image |
| `APP_LAB_RESET_ACCOUNTS` | Six seeded account emails | Exact synthetic accounts eligible for reset-token reuse scenario |

Notes:

- There is no `APP_MODE` or secure/vulnerable selection variable.
- `SPRING_MAIL_USERNAME`/`SPRING_MAIL_PASSWORD` default empty (Mailpit needs no auth).
- `SERVER_PORT` defaults to `8080`.
- Do not expose database credentials or internal hostnames in shared documentation/reports.

## 5. Volumes and data persistence

Named volumes:

| Volume | Container path | Contents |
|---|---|---|
| `nexa_pgdata` | `/var/lib/postgresql/data` | PostgreSQL data |
| `nexa_documents` | `/app/documents` | Uploaded and seeded synthetic document files |

Docker Compose normally prefixes volume names with the project name. Data persists across `docker compose down` and `docker compose restart`; only explicit volume removal (`docker compose down -v`) destroys data.

The synthetic seed is idempotent: it uses stable UUIDs and conflict handling so reruns do not duplicate records or reset seeded user passwords. `SyntheticDocumentSeedInitializer` creates missing physical synthetic PDFs for the six seeded document records at startup without overwriting existing files.

## 6. Startup readiness and health checks

| Service | Health check | Startup behavior |
|---|---|---|
| `postgres` | `pg_isready` every 10s, 5 retries, 10s start period | Must be healthy before backend starts |
| `mailpit` | HTTP spider on `127.0.0.1:8025` every 15s, 5 retries, 10s start period | Must be healthy before backend starts |
| `backend` | HTTP request to `127.0.0.1:8080/api/v1/health` over bash `/dev/tcp`, every 15s, 5s timeout, 10 retries, 180s start period | Waits for healthy Postgres and Mailpit; first startup runs Flyway migrations and seed |
| `frontend` | `wget --spider http://127.0.0.1/` every 15s, 5 retries, 10s start period | Waits for healthy backend |

All services use `restart: unless-stopped`.

If startup fails or remains unhealthy, inspect logs:

```bash
docker compose ps
docker compose logs -f postgres backend frontend mailpit
```

## 7. Verification after deployment

Operational smoke checks:

```bash
docker compose ps
curl http://localhost:8080/api/v1/health
```

Expected health body: `{"status":"UP","database":"UP"}`.

Verify published ports:

```bash
docker compose port frontend 80
docker compose port mailpit 8025
docker compose port backend 8080   # should print nothing
docker compose port postgres 5432  # should print nothing
```

Then verify in browser:

1. Open `http://localhost:8080`, sign in with a seeded synthetic account from [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md), and confirm the role workspace.
2. Open Mailpit at `http://localhost:8025` and trigger a password-reset request for a seeded synthetic account to confirm mail delivery.
3. Confirm customer invoices/documents/tickets, admin dashboard/users/audit, and support-agent ticket views load.

Code verification (optional for lab operators; required for contributors):

```bash
# Backend tests from backend/
mvn test

# Frontend checks from frontend/
npm run lint
npm run type-check
npm test
npm run build
```

Backend tests use H2 in PostgreSQL mode with Flyway disabled and a mocked mail sender, so they do not require the Docker stack. Frontend `npm run build` is also used by the frontend Docker image build.

## 8. Reset procedure

To return the lab to a clean seeded state (destroys all database and document volume data, including exercise-created accounts/files and modified seeded records):

```bash
docker compose down -v
docker compose up --build
```

What happens on reset:

- Containers and named volumes are removed; Postgres data and stored document files are destroyed; Mailpit messages are removed with the container.
- Next startup recreates volumes, applies Flyway migrations and synthetic seed, and creates the six seeded synthetic PDFs.
- In-memory backend state (sessions, rate-limit buckets) is recreated fresh.
- Seeded accounts return to the documented starting password.

For stopping only (preserving data):

```bash
docker compose down
```

Do not use `docker compose down` when a full baseline reset is required.

## 9. Isolation and safety warnings

- This stack is deliberately vulnerable. Run it only on an isolated local machine or isolated lab network.
- Keep published ports bound to `127.0.0.1`. Do not rebind them to `0.0.0.0` or public interfaces.
- Do not expose backend, PostgreSQL, or Mailpit SMTP to untrusted networks; use the base compose file unchanged for student labs.
- Use only synthetic data, synthetic accounts, and the documented lab password. Never connect to production systems, real email relays, or real personal data.
- Mailpit can contain live synthetic reset links/tokens; treat the inbox as lab-sensitive and do not publish screenshots containing raw tokens.
- Raw reset tokens must never be added to API responses or ordinary logs.

## 10. Development override (not for the student lab)

`docker-compose.dev.yml` is a contributor convenience override that exposes backend (`8080:8080`) and PostgreSQL (`5433:5432`) ports on the host. It must not be used for the standard student-facing lab because it breaks network isolation.

If used locally by contributors:

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build
```

The Vite development server (`npm run dev` in `frontend/`, port 5173) proxies `/api/v1` to `http://localhost:8080` so browser cookies remain same-origin. Local source development requires JDK/Maven and Node.js toolchains; see `AGENTS.md`.

## 11. Troubleshooting

### Port already in use

Set alternate host ports before startup.

Bash:

```bash
NGINX_HOST_PORT=8081 MAILPIT_UI_PORT=8026 docker compose up --build
```

PowerShell:

```powershell
$env:NGINX_HOST_PORT='8081'; $env:MAILPIT_UI_PORT='8026'; docker compose up --build
```

Compose derives `APP_BASE_URL` and default `APP_CORS_ALLOWED_ORIGINS` from `NGINX_HOST_PORT`. If you access the app through an additional hostname, set `APP_CORS_ALLOWED_ORIGINS` explicitly.

### Login returns 403 or preflight fails

Confirm the browser origin matches `APP_BASE_URL`/`APP_CORS_ALLOWED_ORIGINS` derivation and that the request sends the `XSRF-TOKEN` cookie with matching `X-XSRF-TOKEN` header. The frontend bootstraps the cookie via `GET /api/v1/health`. For Docker, Nginx serves the SPA and proxies `/api/v1`, keeping same-origin cookies.

### Backend unhealthy or database errors on first start

Inspect logs:

```bash
docker compose logs -f backend postgres mailpit
```

First startup can take time to apply migrations/seed; wait for the health start period. If the database or volumes are in a bad/incompatible state, perform the full reset (`docker compose down -v` then `docker compose up --build`). Also confirm `.env` credentials match `POSTGRES_*` values used by backend (Compose passes them consistently unless overridden separately).

### No reset email in Mailpit

Confirm `backend` and `mailpit` are healthy, request used a seeded synthetic account email (or a registered account), and refresh `http://localhost:8025`. Raw tokens are intentionally absent from API responses and ordinary application logs.

### Password reset rate limited (429)

The reset endpoints have in-memory Bucket4j limits (`5` request capacity/15 min, `10` confirm capacity/60 min by default). Wait for refill, restart backend, or reset the stack; do not remove rate limiting from the lab.
