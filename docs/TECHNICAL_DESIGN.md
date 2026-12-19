# Nexa Services — Technical Design

## Stack

| Component | Technology | Notes |
|---|---|---|
| Backend language | Java 25 | |
| Backend framework | Spring Boot 4.2.x | Spring Framework 7, Jakarta EE 11 |
| Build | Maven | |
| API | Spring MVC REST | Base path `/api/v1` |
| Security | Spring Security | Server-side HTTP session, HTTP-only cookies |
| Persistence | PostgreSQL 16 + Spring Data JPA | Hibernate 7 |
| Migrations | Flyway 11 | |
| Frontend | React 19 + TypeScript + Vite | |
| Routing | React Router 7 | |
| HTTP client | Axios | Sends CSRF token header |
| Server state | TanStack Query v5 | |
| Forms | React Hook Form + Zod | |
| Production frontend | Nginx | Serves build, proxies `/api/v1` |
| Email (lab) | Mailpit | Internal SMTP sink + web UI; no real email sent |
| Rate limiting | Bucket4j `bucket4j_jdk17-core` 8.23.x | In-memory, single-instance |
| Deployment | Docker Compose | |

> All dependency versions must be verified against Spring Boot 4.2.x managed BOMs before introduction.

## Deployment topology

```
                    ┌─────────────────────────────────────────────────────┐
                    │  Docker Compose — lab network (private bridge)       │
                    │                                                       │
 Student browser ──►│  nginx:443/80  ──► backend:8080  ──► postgres:5432  │
 (host port 443)    │                (internal only)   (internal only)     │
                    └─────────────────────────────────────────────────────┘
```

- Only `nginx` binds a host port.
- `backend` and `postgres` are internal-only.
- Nginx serves the React build and proxies `/api/v1/*` to `http://backend:8080`.
- Same-origin arrangement simplifies cookie and CSRF configuration.
- Local development: Vite dev server proxies `/api/v1/*` to `http://localhost:8080`.

## Backend package structure

```
com.nexaservices
  ├── auth/
  │     ├── AuthController
  │     ├── AuthService
  │     ├── PasswordResetService (interface)
  │     ├── SecurePasswordResetService
  │     ├── VulnerablePasswordResetService
  │     └── dto/  (LoginRequest, RegisterRequest, PasswordResetRequest, …)
  ├── user/
  │     ├── UserController
  │     ├── UserService
  │     ├── UserRepository
  │     └── dto/
  ├── invoice/
  │     ├── InvoiceController
  │     ├── InvoiceService (interface)
  │     ├── SecureInvoiceService
  │     ├── VulnerableInvoiceService
  │     ├── InvoiceRepository
  │     └── dto/
  ├── document/
  │     ├── DocumentController
  │     ├── DocumentService (interface)
  │     ├── SecureDocumentService
  │     ├── VulnerableDocumentService
  │     ├── DocumentRepository
  │     └── dto/
  ├── support/
  │     ├── TicketController
  │     ├── TicketService
  │     ├── TicketRepository
  │     ├── MessageRepository
  │     └── dto/
  ├── admin/
  │     ├── AdminController
  │     ├── AdminService
  │     └── dto/
  ├── audit/
  │     ├── AuditEvent  (entity)
  │     ├── AuditRepository
  │     └── AuditService
  ├── security/
  │     ├── SecurityConfig
  │     ├── CsrfConfig
  │     ├── SessionConfig
  │     └── AppUserDetailsService
  ├── config/
  │     ├── AppMode  (enum: SECURE, VULNERABLE)
  │     ├── AppModeConfig  (reads APP_MODE, exposes bean)
  │     ├── StartupValidator  (rejects VULNERABLE in unsafe environments)
  │     └── ModeConditions  (Spring @Conditional helpers)
  ├── common/
  │     ├── PageResponse<T>
  │     └── ApiResponse<T>
  └── exception/
        ├── GlobalExceptionHandler
        └── ErrorResponse
```

## Application mode strategy

```
APP_MODE env var
      │
      ▼
  AppModeConfig
      │  produces AppMode bean
      ▼
  @ConditionalOnAppMode(SECURE)   → SecureInvoiceService
  @ConditionalOnAppMode(VULNERABLE) → VulnerableInvoiceService
```

Each of the four vulnerable features is backed by a service interface with two implementations. Spring conditional configuration selects one at startup. No `if (mode == VULNERABLE)` blocks appear in controllers or shared business code.

`StartupValidator` runs as an `ApplicationListener<ApplicationStartedEvent>` and aborts the JVM with exit code 1 if `VULNERABLE` mode is active and an unsafe condition is detected (e.g. `server.address=0.0.0.0` with no loopback restriction configured, or a detected public network interface).

## Session and CSRF

- `HttpSession` backed by Spring Session (in-memory for the lab; can be switched to Redis).
- Session cookie: `HttpOnly=true`, `SameSite=Strict`, `Secure=true` in production.
- CSRF: Spring Security `CsrfTokenRepository` with `CookieCsrfTokenRepository.withHttpOnlyFalse()` so the React client can read the token from the cookie and send it as the `X-XSRF-TOKEN` header on every mutating request.
- Axios default headers configured globally in `src/services/axios.ts`.

## Entity overview

See `docs/DATABASE_SCHEMA.md` for the full schema.

| Entity | Table | Key relationships |
|---|---|---|
| `User` | `users` | Owns invoices, documents, tickets |
| `Role` | `roles` | Many-to-many with `users` |
| `Invoice` | `invoices` | Many-to-one `users` |
| `Document` | `documents` | Many-to-one `users` |
| `PasswordResetToken` | `password_reset_tokens` | Many-to-one `users` |
| `Ticket` | `tickets` | Many-to-one `users` (customer), nullable `users` (agent) |
| `TicketMessage` | `ticket_messages` | Many-to-one `tickets`, many-to-one `users` |
| `AuditEvent` | `audit_events` | References `users` by ID |

## Error response structure

All API errors return:

```json
{
  "status": 403,
  "error": "Forbidden",
  "message": "Access denied",
  "timestamp": "2026-12-12T10:00:00Z"
}
```

## Frontend structure

```
src/
  services/           ← all Axios API calls, one file per domain
  hooks/              ← custom TanStack Query hooks
  components/
    layout/
    forms/
    tables/
    feedback/         ← loading spinners, empty states, error alerts
  pages/
    auth/
    customer/
    agent/
    admin/
  router/             ← React Router configuration
  types/              ← TypeScript types matching backend DTOs
  utils/
```
