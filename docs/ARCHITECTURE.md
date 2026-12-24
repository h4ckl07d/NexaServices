# Architecture

This document describes the implemented architecture of Nexa Services: a deliberately vulnerable, self-contained Docker Compose training lab. It is derived from the current repository source, Docker configuration, and tests.

## 1. System context and deployment topology

Nexa Services is a browser-facing single-page application (SPA) backed by a Spring Boot REST API and PostgreSQL, with Mailpit acting as a local SMTP sink and web inbox.

```text
Student browser
   |
   | HTTP http://localhost:8080 (127.0.0.1-bound host port)
   v
+-------------------------- Docker bridge network: nexa_lab_net --------------------------+
|                                                                                         |
|  frontend (Nginx 1.27)                                                                  |
|    - serves React SPA static assets from /usr/share/nginx/html                         |
|    - proxies /api/v1/* and /actuator/* to backend:8080                                  |
|    - SPA fallback to /index.html                                                        |
|          |                                                                              |
|          v                                                                              |
|  backend (Spring Boot 4.2 / Java 25, internal port 8080)                               |
|          |                                |                                             |
|          v                                v                                             |
|  postgres (PostgreSQL 16, 5432)      mailpit (SMTP 1025 internal; UI 8025)              |
|                                                                                         |
+-----------------------------------------------------------------------------------------+
                                  ^
                                  | 127.0.0.1:8025 (Mailpit UI, localhost-bound)
                                  Instructor / student browser
```

Published host ports in `docker-compose.yml`:

| Service | Published host binding | Purpose |
|---|---|---|
| `frontend` | `127.0.0.1:${NGINX_HOST_PORT:-8080}:80` | Application UI and `/api/v1` reverse proxy |
| `mailpit` | `127.0.0.1:${MAILPIT_UI_PORT:-8025}:8025` | Mailpit web inbox |
| `backend` | none (`expose: 8080`) | API reachable only inside Docker network and through Nginx |
| `postgres` | none (`expose: 5432`) | Database reachable only by backend |
| `mailpit` SMTP | none (`expose: 1025`) | SMTP reachable only by backend |

The network `nexa_lab_net` is a Docker bridge network. It is intentionally not marked `internal: true` because Docker 29 / Docker Desktop can skip host port publishing for containers on internal networks; isolation is provided by publishing only the two localhost-bound ports and publishing no ports for backend, PostgreSQL, or Mailpit SMTP.

## 2. Runtime components

### 2.1 Frontend container (Nginx)

- Built in `frontend/Dockerfile` using Node 22 to run `npm ci` and `npm run build`.
- Runtime image is `nginx:1.27-alpine`, configured by `infra/nginx/nginx.conf`.
- Serves the Vite build output and falls back to `index.html` for client-side routes.
- Proxies `/api/v1/` to `http://backend:8080` and forwards `X-Forwarded-For`, `X-Forwarded-Proto`, and the `X-XSRF-TOKEN` header.
- Proxies `/actuator/` to the backend; actuator exposure is limited by backend configuration to `health` and `info`, with health details hidden.
- Adds response headers `X-Content-Type-Options: nosniff`, `X-Frame-Options: SAMEORIGIN`, and `Referrer-Policy: strict-origin-when-cross-origin`; disables server token disclosure.

### 2.2 Backend container (Spring Boot)

- Built with Maven and Eclipse Temurin 25 in `backend/Dockerfile`; runs as non-root user `nexaapp` on `eclipse-temurin:25-jre-noble`.
- Listens on port 8080 inside the container (`SERVER_ADDRESS=0.0.0.0` in Compose so Nginx can reach it), with no host port mapping.
- Uses Spring Web MVC, Spring Security, Spring Data JPA, Bean Validation, Flyway, Spring Mail, and Bucket4j.
- Container image pre-creates `/app/documents` and a synthetic sample target `/tmp/nexa-lab-fixtures/traversal-target.txt`.
- Environment config comes from `backend/src/main/resources/application.yml` plus Compose environment variables. `application-test.yml` overrides settings for tests using in-memory H2 and a mocked `JavaMailSender`.

### 2.3 PostgreSQL

- `postgres:16-alpine` with named volume `nexa_pgdata` mounted at `/var/lib/postgresql/data`.
- No host port; reachable by the backend at `postgres:5432`.
- Flyway is the schema authority (`spring.jpa.hibernate.ddl-auto=none`).

### 2.4 Mailpit

- `axllent/mailpit:latest`, capturing all lab email on internal SMTP port 1025.
- Named environment `MP_MAX_MESSAGES=200`; inbox UI published only on `127.0.0.1:${MAILPIT_UI_PORT:-8025}`.
- Receives password-reset emails and is the only channel carrying raw reset links/tokens.

### 2.5 Readiness and startup ordering

- `postgres`, `mailpit`, `backend`, and `frontend` all define health checks.
- `backend` depends on healthy `postgres` and `mailpit`.
- `frontend` depends on healthy `backend`.
- `backend` health check calls `GET /api/v1/health` over bash `/dev/tcp` (no extra packages in the JRE image); start period is 180 seconds with 10 retries to accommodate first-start migrations and seeding.
- All services use `restart: unless-stopped`.

## 3. Backend architecture

### 3.1 Package structure

Root package: `com.nexaservices` under `backend/src/main/java/com/nexaservices/`.

| Package | Responsibility | Key classes |
|---|---|---|
| `admin` | Administrative oversight and account/role management | `AdminController`, `AdminService`, `AdminRole`, DTOs, `InvalidAdministrativeRequestException` |
| `audit` | Append-only security audit records | `AuditLog`, `AuditLogRepository`, `AuditService` |
| `auth` | Registration, login/logout, password-reset workflow | `AuthController`, `AuthService`, `PasswordResetService`, `SecurePasswordResetService`, `VulnerablePasswordResetService`, `PasswordResetToken`, token repository, exceptions |
| `common` | Public health and pagination envelope | `HealthController`, `PageResponse` |
| `config` | Typed configuration, startup notice | `AppProperties`, `LabStartupNotice` |
| `document` | Document metadata, upload/download/delete, file storage | `DocumentController`, `DocumentService`, `SecureDocumentService`, `VulnerableDocumentService`, `DocumentRepository`, `DocumentStorageService`, `SyntheticDocumentSeedInitializer` |
| `exception` | Uniform API errors | `ErrorResponse`, `GlobalExceptionHandler`, `ResourceNotFoundException`, `RateLimitExceededException` |
| `invoice` | Customer and admin invoice listing/search/detail | `InvoiceController`, `InvoiceService`, `SecureInvoiceService`, `VulnerableInvoiceService`, `InvoiceRepository`, `InvoiceStatus` |
| `ratelimit` | Password-reset rate limiting | `InMemoryRateLimiter`, `PasswordResetRateLimitInterceptor`, `WebMvcRateLimitConfiguration` |
| `security` | HTTP security, sessions, CSRF, CORS, authentication principal | `SecurityConfig`, `AppUserDetailsService`, `AppUserPrincipal`, `SessionAuthenticationService`, `SessionSecurityConfiguration` |
| `ticket` | Customer, agent, and admin support-ticket workflows | `TicketController`, `TicketService`, `TicketStatusPolicy`, `Ticket`, `TicketMessage`, repositories, DTOs, exceptions |
| `user` | Current-user profile and user/role persistence | `UserController`, `UserService`, `User`, `Role`, repositories, DTOs |

### 3.2 Layering

- **Controllers** expose REST endpoints under `/api/v1`, validate request DTOs/parameters, apply `@PreAuthorize` role checks, and return DTO records or `ResponseEntity`. They never expose JPA entities directly.
- **Services** contain business rules: ownership checks, ticket state transitions, document validation/storage, invoice queries, password-reset lifecycle, administrative safeguards, and audit recording.
- **Repositories** are Spring Data JPA interfaces with JPQL queries for owner-scoped searches and admin queries.
- **DTO records** shape all JSON input/output. Responses omit password hashes, session identifiers, and reset tokens.
- **Exception handling** is centralized in `GlobalExceptionHandler`, producing a consistent `ErrorResponse` with HTTP status, reason phrase, message, and timestamp.

### 3.3 Active service implementations (always-vulnerable model)

The lab has no runtime secure/vulnerable mode. Some `Secure*` classes remain in the codebase only as non-bean shared base implementations that the active vulnerable services extend to reuse the rest of the behavior:

| Interface | Active Spring bean | Retained non-bean base |
|---|---|---|
| `DocumentService` | `VulnerableDocumentService` | `SecureDocumentService` |
| `InvoiceService` | `VulnerableInvoiceService` | `SecureInvoiceService` |
| `PasswordResetService` | `VulnerablePasswordResetService` | `SecurePasswordResetService` |

`VulnerableStrategySelectionTest` asserts that the context contains the vulnerable implementations as the active beans. There is no `APP_MODE` property, secure/vulnerable toggle, or activation endpoint.

### 3.4 Persistence and schema management

- Flyway migrations live in `backend/src/main/resources/db/migration/` (`V0` placeholder, `V1` through `V7`).
- The base Compose configuration sets `SPRING_FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/dev-seed`, so fresh deployments apply schema migrations plus the repeatable synthetic seed `R__synthetic_development_data.sql`.
- `SyntheticDocumentSeedInitializer` runs at startup and ensures physical PDF files exist for the six seeded document records when missing, without overwriting existing files.
- See [DATABASE.md](DATABASE.md) for exact schema details.

### 3.5 Configuration (`AppProperties`)

`app.*` properties are bound to `AppProperties`:

- `app.base-url` — base URL used in reset links.
- `app.cors.allowed-origins` — comma-separated browser origins allowed with credentials.
- `app.document.root` — filesystem root for document storage (Compose: `/app/documents`, volume `nexa_documents`).
- `app.password-reset.token-expiry-minutes` (default 15) and `app.password-reset.from-address`.
- `app.rate-limit.reset-request.*` and `app.rate-limit.reset-confirm.*` — capacity and refill minutes.
- `app.lab.reset-account-emails` — exact synthetic account emails eligible for the token-reuse training behavior.

## 4. Frontend architecture

Root: `frontend/src/`. Stack: React 19, TypeScript, Vite 6, React Router 7, TanStack React Query 5, Axios, React Hook Form, Zod, Tailwind CSS, Lucide icons.

### 4.1 Directory structure

| Path | Responsibility |
|---|---|
| `main.tsx`, `App.tsx` | Entry point and router provider; providers wrap `App` |
| `router/router.tsx` | All browser routes and role-protected route shells |
| `router/RoleProtectedRoute.tsx` | UX-only role guard (redirects anonymous to `/login`, role mismatch to the user's workspace) |
| `providers/AuthProvider.tsx`, `auth-context.ts` | Current-user query, login/register/logout/refresh, shared API error message helper |
| `providers/QueryProvider.tsx`, `queryClient.ts` | TanStack Query client provider |
| `providers/NotificationProvider.tsx`, `notification-context.ts` | Toast notifications |
| `services/axios.ts` | Axios instance, cookie/XSRF bootstrap via `/health`, multipart header handling |
| `services/auth.ts` | Auth/profile API functions |
| `services/customer.ts` | Customer profile, invoices, documents, tickets API functions |
| `services/agent.ts` | Support-agent ticket API functions |
| `services/admin.ts` | Admin dashboard, users, tickets, audit API functions |
| `pages/HomePage.tsx`, `NotFoundPage.tsx`, `WorkspacePage.tsx` | Public landing, 404, shared workspace copy |
| `pages/auth/*` | Login, registration, forgot-password, reset-password, shared auth frame |
| `pages/customer/CustomerPages.tsx` | Dashboard, profile, invoice list/detail, documents, support tickets |
| `pages/support/SupportPages.tsx` | Support dashboard, assigned ticket list/detail |
| `pages/admin/AdminPages.tsx` | Admin dashboard, users, user detail, tickets, ticket detail, settings |
| `components/` | Reusable feedback (`ErrorState`, `LoadingState`, `EmptyState`, `ConfirmDialog`), forms (`Button`, `TextField`), layout (`AppLayout`, `Sidebar`, `TopNavigation`), tables (`DataTable`) |
| `types/auth.ts`, `utils/workspace.ts` | Shared auth types and workspace path selection (`ADMIN` > `SUPPORT_AGENT` > `CUSTOMER`) |
| `*.test.*` | Vitest + Testing Library tests for components, auth context, role guard, and role workspaces |

### 4.2 Routes

Public routes:

- `/` — landing page
- `/login`, `/register`, `/forgot-password`, `/reset-password`

Role-protected workspaces:

- `/customer/*` (`CUSTOMER`): `dashboard`, `profile`, `invoices`, `invoices/:id`, `documents`, `support`, `support/:id`
- `/support/*` (`SUPPORT_AGENT`): `dashboard`, `tickets`, `tickets/:id`
- `/admin/*` (`ADMIN`): `dashboard`, `users`, `users/:id`, `tickets`, `tickets/:id`, `settings`
- `*` — not-found page

Frontend route guards are user-experience routing only; backend authorization remains authoritative.

### 4.3 Authentication, CSRF, and API flow

1. On application load, `AuthProvider` runs `getCurrentUser()`: it calls `GET /api/v1/health` to bootstrap the CSRF cookie, then calls `GET /api/v1/users/me`.
2. `GET /health` causes the backend `CsrfCookieFilter` / `CookieCsrfTokenRepository` to create the non-HttpOnly `XSRF-TOKEN` cookie if absent.
3. For unsafe methods (`POST`, `PUT`, `PATCH`, `DELETE`), the Axios request interceptor reads `XSRF-TOKEN` from `document.cookie` and sends it as `X-XSRF-TOKEN`. If the cookie is missing, it first calls `GET /health`.
4. Session cookies are sent same-origin with `withCredentials: true`; in Docker, Nginx serves the SPA and proxies `/api/v1` to the backend so cookies stay first-party. In local Vite development, Vite proxies `/api/v1` to `http://localhost:8080`.
5. Responses with `401` clear/re-check auth state through the shared error handling; `403` is presented as access denied without treating frontend visibility as a security control.
6. Multipart document uploads remove the default JSON `Content-Type` header so the browser supplies the multipart boundary.

## 5. Request and data flows

### 5.1 Login / session creation

1. Browser `POST /api/v1/auth/login` through Nginx (with CSRF cookie/header when required).
2. `AuthController` validates `LoginRequest`; `AuthService.authenticate` delegates to Spring Security `AuthenticationManager` / `DaoAuthenticationProvider` with `AppUserDetailsService` and BCrypt.
3. On success, `SessionAuthenticationService` applies session authentication strategy (`ChangeSessionIdAuthenticationStrategy`) and saves the security context into the server-side HTTP session (`HttpSessionSecurityContextRepository`).
4. Response is `200` with `UserProfileResponse`; `JSESSIONID` cookie is set with `HttpOnly`, `SameSite=Strict`, and configurable `Secure`.
5. Protected requests authenticate from the session cookie; `@PreAuthorize` and service ownership checks authorize access.

### 5.2 Registration

`POST /api/v1/auth/register` normalizes email (trim + lowercase), checks case-insensitive uniqueness, encodes the password with BCrypt, assigns only the `CUSTOMER` role, persists the user, authenticates the new account, saves the session context, and returns `201` with the profile.

### 5.3 Document upload/download

- Upload (`multipart/form-data`) validates file presence/size/name extension/content type/magic bytes, generates a UUID-based storage filename, writes under configured document root via `DocumentStorageService`, persists metadata, and records rollback cleanup if metadata persistence fails.
- Download by reference (`GET /documents/{reference}/download` or `GET /documents/download?reference=...`) calls the active `DocumentService.downloadByReference`. On the path route, an optional `reference` query parameter overrides the path value when present; without it, the path value is used so normal UUID downloads and ownership checks are unchanged. The active `VulnerableDocumentService` resolves a relative reference against `app.document.root` or accepts an absolute path, normalizes it without containment or ownership checks, and returns any existing regular file readable by the backend process (`text/plain`, fixed metadata ID `00000000-0000-4000-8000-000000000042`). Non-file, blank, or malformed references fall back to shared UUID/ownership behavior.
- See [SECURITY_DESIGN.md](SECURITY_DESIGN.md) for the file-storage and reference-resolution boundaries.

### 5.4 Password reset

`POST /api/v1/auth/password-reset/request` always returns a generic `202`; if the account exists, prior unused tokens are invalidated, a new token is stored as a BCrypt hash with expiry, and a reset link is emailed via Mailpit. `POST /api/v1/auth/password-reset/confirm` validates the token and updates the password; exact configured synthetic lab accounts have reusable tokens until expiry, while other accounts have single-use tokens. Both endpoints pass through the Bucket4j rate-limit interceptor.

### 5.5 Support tickets

Customer, agent, and admin endpoints share `TicketService` and `TicketStatusPolicy`. Ownership checks restrict customers to their own tickets and agents to tickets currently assigned to them. Administrators can list/view all tickets, assign users holding `SUPPORT_AGENT`, and apply permitted transitions (including `RESOLVED -> CLOSED`). Actions are audited.

### 5.6 Admin workflows

`AdminController` is class-level `@PreAuthorize("hasRole('ADMIN')")`. `AdminService` computes dashboard counts from repositories, lists/views users, updates account status and roles with self-deactivation/last-active-admin protections, and lists audit logs newest-first. All admin DTOs exclude password hashes and session/reset data.

## 6. Security boundaries

- **External boundary:** only the Nginx frontend (`127.0.0.1:8080` default) and Mailpit UI (`127.0.0.1:8025` default) are reachable from the host by default. Backend, PostgreSQL, and SMTP are not host-published in the base stack.
- **HTTP boundary:** Nginx terminates the browser-facing HTTP entry point, applies baseline security headers, and proxies API traffic to the backend. Browser clients access API through the same origin.
- **Authentication boundary:** server-side sessions with `JSESSIONID`; session fixation protection; logout invalidates session and expires cookie; disabled accounts fail authentication (`isEnabled`).
- **CSRF boundary:** cookie-based double-submit CSRF for unsafe methods; missing/mismatched token is rejected with `403`.
- **Authorization boundary:** backend Spring Security URL rules and `@PreAuthorize` role checks, plus service-layer ownership checks for invoices, documents, and tickets; intentional gaps exist in the always-vulnerable training implementations documented in [SECURITY_DESIGN.md](SECURITY_DESIGN.md).
- **Data boundary:** synthetic seed data only; passwords hashed with BCrypt; reset token secrets stored hashed; DTO projections exclude secrets; audit descriptions exclude secrets/raw tokens.
- **Filesystem boundary:** document storage root configurable via `APP_DOCUMENT_ROOT`; storage names server-generated; containment checks reject absolute/nested paths and symlink escapes for normal storage operations. The intentional V1 reference-download path can read files readable by the non-root backend process inside the backend container (for example `/etc/passwd`); it does not directly expose the host filesystem or other containers.
- **Operational boundary:** base Compose intentionally omits backend/Postgres/SMTP host ports; `docker-compose.dev.yml` exposes them for contributors and must not be used for the student lab.

## 7. Testing and verification architecture

- Backend tests (`backend/src/test/java/com/nexaservices/`) use Spring Boot test support with H2 in PostgreSQL mode (`application-test.yml` and `src/test/resources/schema.sql`), Flyway disabled for tests, and mocked `JavaMailSender`. Coverage includes auth/session/CSRF, CORS preflight, rate limits, admin, tickets, documents, invoices, vulnerable scenario behavior, and strategy selection.
- Frontend tests (`frontend/src/**/*.test.*`) use Vitest, jsdom, and Testing Library for components, routing guard, auth context, and role pages.
- Verification commands are documented in [DEPLOYMENT.md](DEPLOYMENT.md).
