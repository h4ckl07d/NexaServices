# Dependency Compatibility Notes

This file captures dependency/tooling notes for contributors. It is not the student quick-start path.

## Supported lab runtime path

The supported way to run Nexa Services is Docker Compose:

```bash
docker compose up --build
```

No local Java/Maven/Node/Postgres installation is required for that path.

## Current stack (high level)

- Backend: Java 25, Spring Boot 4.x (Maven)
- Frontend: React 19, TypeScript, Vite
- Database: PostgreSQL 16 (Docker service)
- Migrations: Flyway
- Mail: Spring Mail + Mailpit (lab SMTP sink)
- Rate limiting: Bucket4j (`bucket4j_jdk17-core`) wired as an in-memory limiter for password-reset endpoints, configurable via `app.rate-limit.*` and covered by `PasswordResetRateLimitIntegrationTest`

## Local contributor tooling (optional)

If developing outside Docker, use versions compatible with the project manifests:

- JDK compatible with backend `java.version` (currently 25)
- Maven 3.9+
- Node.js 22.x LTS recommended (Vite/React toolchain)
- Docker Desktop / Docker Compose for containerized runs

## Compatibility cautions

- Spring Boot major versions manage many dependency versions via BOM; prefer BOM-managed versions unless there is a documented reason.
- Keep Jakarta (`jakarta.*`) APIs aligned with Spring Boot 4.
- Avoid adding framework-coupled starters for rate limiting unless they match the project's single-instance Docker lab needs.
- Do not introduce dependencies that require external cloud services for core lab operation.

## Verification commands (optional contributor workflow)

Backend:
```bash
cd backend
mvn test
```

Frontend:
```bash
cd frontend
npm run lint
npm run type-check
npm test
npm run build
```

Docker config validation:
```bash
docker compose -f docker-compose.yml config
```
