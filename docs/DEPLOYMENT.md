# Deployment Guide (Docker Lab)

This document describes the supported deployment model for Nexa Services: a self-contained, deliberately vulnerable Docker Compose training lab.

## Deployment model

- Single-command local/lab startup: `docker compose up --build`
- No local Java, Maven, Node.js, or PostgreSQL installation required for the standard path.
- The application always runs the vulnerable training implementations. There is no `APP_MODE`, no secure/vulnerable toggle, and no instructor activation endpoint.
- Synthetic seed data loads automatically on a fresh deployment.

## Services and network

| Service | Role | Host exposure | Notes |
|---|---|---|---|
| `frontend` (Nginx) | Serves frontend build and proxies `/api/v1` | `127.0.0.1:${NGINX_HOST_PORT:-8080} -> 80` | Only student-facing service; image built from `frontend/Dockerfile` |
| `backend` | Spring Boot API | None | Internal Docker network only |
| `postgres` | PostgreSQL database | None | Internal Docker network only; data stored in named volume |
| `mailpit` | SMTP sink + web inbox | `127.0.0.1:${MAILPIT_UI_PORT:-8025} -> 8025` (UI) | SMTP port 1025 is internal only |

All services run on a private Docker bridge network (`nexa_lab_net`).

## Ports and URLs

- Application: http://localhost:8080 by default (`NGINX_HOST_PORT`)
- Mailpit UI: http://localhost:8025 by default (`MAILPIT_UI_PORT`)
- Backend API: not published to host; reachable through the frontend/Nginx proxy at `http://localhost:8080/api/v1/*`
- PostgreSQL: not published to host
- Mailpit SMTP: not published to host

Published ports bind to localhost (`127.0.0.1`) to reduce accidental exposure. Do not rebind them to public interfaces.

## Environment variables

The Compose stack supports the following variables (see `.env.example`):

| Variable | Default | Purpose |
|---|---:|---|
| `NGINX_HOST_PORT` | `8080` | Localhost port for the frontend/Nginx entry point |
| `MAILPIT_UI_PORT` | `8025` | Localhost port for Mailpit web UI |
| `POSTGRES_DB` | `nexadb` | Database name |
| `POSTGRES_USER` | `nexauser` | Database user |
| `POSTGRES_PASSWORD` | (example placeholder) | Database password; set a local value before use |
| `APP_BASE_URL` | `http://localhost:8080` | Base URL used in password-reset links |

Additional backend properties can be overridden with environment variables when needed (for example `APP_DOCUMENT_ROOT`, `APP_LAB_DOCUMENT_FIXTURE`, `APP_LAB_RESET_ACCOUNTS`, `APP_RESET_FROM_ADDRESS`, `APP_RATE_LIMIT_RESET_REQUEST_CAPACITY`, and `APP_RATE_LIMIT_RESET_CONFIRM_CAPACITY`). Use instructor judgement before changing these; they are configured for the standard lab by Compose/application defaults.

Notes:
- There is no `APP_MODE` variable and no secure/vulnerable selection variable.
- The backend is configured for the containerized lab network; do not copy the dev override settings into a student-facing deployment.

## Volumes and data persistence

Named volumes:

- `nexa_pgdata`: PostgreSQL data
- `nexa_documents`: stored synthetic document files

Data persists across normal `docker compose down` / `up` cycles. The synthetic seed is designed to be idempotent; it initializes expected lab records and does not rely on manual SQL steps.

## Startup and readiness

- `postgres`, `mailpit`, `backend`, and `frontend` have container health checks.
- `backend` waits for healthy Postgres and Mailpit before starting.
- `frontend` waits for a healthy backend before starting.
- On first startup, Flyway applies migrations and the synthetic seed location, then the application creates/ensures physical synthetic document files needed by the lab.
- All services use `restart: unless-stopped`, so they restart after a daemon restart or transient failure until explicitly stopped.

If startup fails, inspect logs:

```bash
docker compose logs -f postgres backend frontend mailpit
```

## Reset procedure

To reset the lab completely (destroys database and document volume data):

```bash
docker compose down -v
docker compose up --build
```

This is the recommended way to return to a known-good training state.

## Isolation and safety warnings

- This stack is deliberately vulnerable. Run it only in an isolated local/lab environment.
- Do not expose it to the public internet, untrusted networks, or shared hosts.
- Keep published ports bound to localhost.
- Use only synthetic data and synthetic demo credentials.
- Mailpit may contain password-reset links for synthetic accounts; treat the inbox as lab-sensitive.

## Dev override (not for student lab)

`docker-compose.dev.yml` is a contributor convenience override. It publishes backend/Postgres ports and may load development-only settings. Do not use it for the standard student-facing lab flow described in the README.
