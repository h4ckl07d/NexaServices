# Security Design

This document describes the security architecture, controls, intentional weaknesses, and isolation boundaries of the Nexa Services training lab. It reflects the current implementation and is intended for operators, instructors, and reviewers.

## 1. Security model overview

Nexa Services is an **always-vulnerable, self-contained training lab**. It is never configured as a secure production system and has no runtime mode switch:

- No `APP_MODE` property.
- No secure/vulnerable strategy selection or activation endpoint.
- No UI toggle for security behavior.
- The active Spring beans are always the vulnerable implementations: `VulnerableDocumentService`, `VulnerableInvoiceService`, and `VulnerablePasswordResetService`.
- `SecureInvoiceService`, `SecureDocumentService`, and `SecurePasswordResetService` remain in the codebase only as non-bean base classes that the active services extend to reuse all non-training behavior.
- `VulnerableStrategySelectionTest` verifies that the vulnerable implementations are the active beans.

The lab intentionally contains **four intentional weakness scenarios**:

| ID | Category | Surface | Bound |
|---|---|---|---|
| V1 | Path traversal / file access control weakness | Document download by reference | Any regular file readable by the backend process inside the container can be reached via relative traversal or an absolute path (for example `../../../etc/passwd`); the host filesystem is not directly exposed |
| V2 | Broken object-level authorization / IDOR | Customer invoice detail by UUID | Existing synthetic invoice data only; no mutation endpoint on this path |
| V3 | Bounded SQL/JPQL injection | Customer invoice search | Only synthetic invoice data; destructive/multi-statement keywords and control characters rejected; admin search parameterized |
| V4 | Reusable password-reset tokens | Password reset confirm / Mailpit flow | Only exact synthetic accounts configured in `app.lab.reset-account-emails`; hashing, expiry, and rate limits remain active |

Everything outside those four scenarios is intended to behave as a normally secured application. If a tester discovers behavior outside these bounds, treat it as an unintended defect.

## 2. Identity, session, and authentication

### 2.1 Registration

- `POST /api/v1/auth/register` accepts first name, last name, email, password, and optional phone.
- Email is normalized to trimmed lowercase; uniqueness is enforced case-insensitively by service check and database unique constraint.
- Password must be 12–72 characters and is stored only as a BCrypt hash (`BCryptPasswordEncoder`).
- The new user always receives only the `CUSTOMER` role. Role/authority fields supplied by the client are ignored (`@JsonIgnoreProperties(ignoreUnknown = true)`), preventing registration-time privilege escalation.
- Successful registration creates an authenticated server-side session and returns `201`.

### 2.2 Login and logout

- Authentication uses Spring Security `DaoAuthenticationProvider` with `AppUserDetailsService` and BCrypt password verification.
- Emails are normalized before authentication lookup.
- Disabled accounts (`users.enabled = false`) fail authentication.
- Failed login returns a generic `401` (`Authentication required`) without distinguishing unknown email, wrong password, or disabled account.
- On successful login/registration, `SessionAuthenticationService` invokes `ChangeSessionIdAuthenticationStrategy` (session fixation protection) and persists the `SecurityContext` in `HttpSessionSecurityContextRepository`.
- Logout calls `SecurityContextLogoutHandler` with session invalidation and authentication clearing enabled, then emits an expired `JSESSIONID` cookie (`Max-Age=0`, `HttpOnly`, `SameSite=Strict`, matching `Secure` setting).

### 2.3 Session cookie configuration

From `application.yml`:

- Cookie name: `JSESSIONID` (Servlet container default).
- `http-only: true`.
- `same-site: strict`.
- `secure: ${SERVER_SESSION_COOKIE_SECURE:false}` — default `false` for local HTTP lab; set `true` when serving over HTTPS.
- Session timeout: `30m`.
- Server-side session store: in-memory HTTP session local to the single backend process.

`AppUserPrincipal` stored in the session contains the user ID, email, password hash (as required by Spring Security `UserDetails`), enabled flag, and granted authorities (`ROLE_<role>`). It is not serialized to clients.

### 2.4 Password reset lifecycle

`POST /api/v1/auth/password-reset/request`:

- Always returns the same generic `202` body whether or not the email matches an account.
- If the account exists:
  - Marks prior unused tokens for that user as used.
  - Generates a random UUID token ID and a 32-byte cryptographically random secret (`SecureRandom`, Base64 URL without padding).
  - Stores only `BCrypt(secret)` in `password_reset_tokens.token_hash`; the raw token (`tokenId.secret`) exists only in the outbound email and request memory.
  - Sets expiry using `app.password-reset.token-expiry-minutes` (default 15 minutes).
  - Sends the link `{app.base-url}/reset-password?token={rawToken}` via `JavaMailSender` to Mailpit (SMTP `mailpit:1025` in Compose).
- Raw reset tokens are never included in API responses or ordinary application logs. Mailpit is the intended local delivery channel and should be treated as lab-sensitive.

`POST /api/v1/auth/password-reset/confirm`:

- Parses `tokenId.secret`; the token row is loaded with `PESSIMISTIC_WRITE` locking.
- Validates expiry and BCrypt hash match.
- For non-lab accounts, successful confirmation marks all unused tokens for the user as used (including the current token) via `invalidateUnusedForUser`, giving single-use behavior.
- For accounts whose email matches `app.lab.reset-account-emails` (exact configured synthetic list, default six seeded accounts), the active `VulnerablePasswordResetService` updates the password and invalidates other unused tokens **except** the current token (`invalidateUnusedForUserExcept`). The current token therefore remains valid and reusable until its expiry. This is the bounded V4 training behavior.
- Invalid, expired, tampered, or (for normal accounts) reused tokens return `400` with `Reset token is invalid or expired`.

### 2.5 Password-reset rate limiting

- `PasswordResetRateLimitInterceptor` is registered by `WebMvcRateLimitConfiguration` for `/api/v1/auth/password-reset/request` and `/api/v1/auth/password-reset/confirm`.
- `InMemoryRateLimiter` uses Bucket4j buckets keyed by `endpointType|clientKey`, stored in a `ConcurrentHashMap` local to one backend process.
- Client key: first address in `X-Forwarded-For` if present (Nginx sets it), otherwise `request.getRemoteAddr()`.
- Defaults from `application.yml`:
  - Reset request: capacity 5, interval refill every 15 minutes.
  - Reset confirm: capacity 10, interval refill every 60 minutes.
- Overrides: `app.rate-limit.reset-request.capacity`, `app.rate-limit.reset-request.refill-minutes`, `app.rate-limit.reset-confirm.capacity`, `app.rate-limit.reset-confirm.refill-minutes` (environment variables `APP_RATE_LIMIT_RESET_*`).
- Exceeded limit throws `RateLimitExceededException`, returned as `429` with the standard `ErrorResponse` shape.
- State is in-memory and single-replica by design; restarting the backend resets buckets. Tests override capacities/refill via `application-test.yml` to make scenarios reproducible while `PasswordResetRateLimitIntegrationTest` verifies 429 behavior.

## 3. CSRF, CORS, and browser security

### 3.1 CSRF protection

- Spring Security CSRF is enabled with `CookieCsrfTokenRepository.withHttpOnlyFalse()` so the SPA can read the `XSRF-TOKEN` cookie and echo it as the `X-XSRF-TOKEN` header.
- A `CsrfCookieFilter` runs after `CsrfFilter` and generates/saves a token cookie if none exists. `GET /api/v1/health` is used by the frontend as the bootstrap call.
- All unsafe HTTP methods (`POST`, `PUT`, `PATCH`, `DELETE`) require a matching CSRF token, including public endpoints such as login, registration, and password reset.
- Missing or invalid CSRF tokens are rejected with `403` through Spring Security / the JSON access-denied handler.
- Frontend Axios interceptor (`frontend/src/services/axios.ts`) reads `XSRF-TOKEN` from `document.cookie`, calls `/health` if absent, and sets `X-XSRF-TOKEN` on unsafe requests.
- Multipart uploads remove Axios's default JSON `Content-Type` so the browser generates the multipart boundary while preserving the CSRF header.

### 3.2 CORS

- `SecurityConfig` registers a `CorsConfigurationSource` for `/api/**` from `app.cors.allowed-origins` (comma-separated).
- Allowed methods: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`.
- Allowed headers: `Authorization`, `Content-Type`, `X-XSRF-TOKEN`, `X-Requested-With`.
- Credentials allowed (`Access-Control-Allow-Credentials: true`), max age 3600 seconds.
- Compose derives default allowed origins from `NGINX_HOST_PORT`: `http://localhost:<port>`, `http://127.0.0.1:<port>`, and `http://localhost:5173` (Vite dev), so browser preflights with an `Origin` header succeed through the proxy.
- `ComposeCorsPreflightIntegrationTest` verifies allowed-origin preflight behavior.

### 3.3 HTTP response headers and proxy

Nginx (`infra/nginx/nginx.conf`) sets:

- `X-Content-Type-Options: nosniff`
- `X-Frame-Options: SAMEORIGIN`
- `Referrer-Policy: strict-origin-when-cross-origin`
- `server_tokens off`

Nginx proxies `/api/v1/` and `/actuator/` to the backend, forwarding `X-Forwarded-For`, `X-Forwarded-Proto`, and `X-XSRF-TOKEN`. The browser accesses the API through the same origin as the SPA, preserving first-party session cookie and CSRF behavior.

## 4. Authorization model

### 4.1 Enforcement layers

1. **HTTP security rules (`SecurityConfig`)**
   - Public: `/api/v1/auth/login`, `/api/v1/auth/register`, `/api/v1/auth/password-reset/**`, `/api/v1/health`, `/actuator/health`, `/actuator/info`.
   - Authenticated any role: `/api/v1/users/me`.
   - All other requests require authentication.
   - Unauthenticated requests receive `401` JSON (`Authentication required`), not a login redirect.
2. **Method security (`@EnableMethodSecurity`, `@PreAuthorize`)**
   - Customer endpoints require `hasRole('CUSTOMER')`.
   - Agent endpoints require `hasRole('SUPPORT_AGENT')`.
   - Admin endpoints require `hasRole('ADMIN')`; `AdminController` has class-level `@PreAuthorize("hasRole('ADMIN')")`.
   - Access denied for an authenticated user returns `403` JSON (`Access denied`).
3. **Service-level ownership and business rules**
   - Invoices: customer list is owner-scoped (`findByOwner_Id` / `findByOwner_IdAndStatus`); customer search in the shared base is owner-scoped; admin paths operate globally.
   - Documents: metadata, download, and delete enforce `document.owner.id == callerId` unless admin; upload targets caller (customer) or explicit existing `ownerId` (admin).
   - Tickets: customers can access only tickets where `customer.id == callerId`; agents can access only tickets where `agent.id == callerId`; admins can access all tickets. Violations throw `AccessDeniedException` → `403`.
   - Admin safeguards: cannot deactivate own account; cannot remove own `ADMIN` role; at least one active administrator must remain; assignment requires target user to hold `SUPPORT_AGENT`.
4. **Frontend guards (UX only)**
   - `RoleProtectedRoute` redirects anonymous users to `/login` and role-mismatched users to their workspace.
   - `Sidebar`, `getWorkspacePath`, and page controls guide navigation but are not security boundaries.

### 4.2 Role capability summary

| Capability | CUSTOMER | SUPPORT_AGENT | ADMIN |
|---|---:|---:|---:|
| Register/login/logout/reset | Yes | Yes (login/reset) | Yes (login/reset) |
| View/update own profile | Yes | Yes | Yes |
| Customer invoice list/search/detail | Yes (intentional gaps in detail/search) | No | Global via admin endpoints |
| Customer document list/metadata/download/upload/delete | Own documents (plus reference path-traversal behavior) | No | Any document metadata/delete; upload for owner |
| Customer tickets | Own tickets/messages | Assigned tickets/messages/status | All tickets/status/assignment |
| Admin dashboard/users/roles/audit | No | No | Yes |

### 4.3 Administrative safeguards and auditing

- Account status change: same status is a no-op; self-deactivation returns `400`; deactivating the last active admin returns `400`; changes record `ADMIN_ACCOUNT_STATUS_CHANGED`.
- Role replacement: roles are validated against `CUSTOMER`, `SUPPORT_AGENT`, `ADMIN`; self-removal of `ADMIN` and last-active-admin removal return `400`; same role set is a no-op; changes record `ADMIN_USER_ROLES_CHANGED`.
- Ticket actions record `TICKET_CREATED`, `TICKET_MESSAGE_ADDED`, `TICKET_STATUS_CHANGED`, and `TICKET_ASSIGNED`.
- Document downloads record `DOCUMENT_DOWNLOAD`.
- Audit rows contain actor ID, event type, description, optional IP address, and timestamp. Descriptions contain IDs/status text only; they do not include passwords, hashes, session IDs, or raw reset tokens.

## 5. Intentional vulnerabilities and secure base comparison

| Area | Active vulnerable behavior | Secure behavior available in base / remediation direction |
|---|---|---|
| Document reference download | `VulnerableDocumentService.downloadByReference` resolves relative references against `app.document.root` or accepts absolute paths, normalizes the path, and if it is a regular file returns its content (`text/plain`, fixed metadata ID `00000000-0000-4000-8000-000000000042`) without document-root containment or ownership checks. Non-file/blank/malformed values delegate to UUID/reference lookup, where ownership checks apply. | `SecureDocumentService.downloadByReference` accepts only a UUID reference, looks up the document, enforces ownership, then loads the stored file through `DocumentStorageService` containment checks. |
| Customer invoice detail | `VulnerableInvoiceService.getById` for `admin=false` returns any existing invoice by UUID without checking `owner_id`; missing invoice returns `404`. | `SecureInvoiceService.getById` enforces owner equality unless admin. |
| Customer invoice search | `VulnerableInvoiceService.search` validates the query with a blocklist (rejects `;`, `--`, `/*`, `*/`, CR/LF, and keywords `select`, `insert`, `update`, `delete`, `drop`, `truncate`, `alter`, `create`, `merge`, `union`, `join` case-insensitively), then concatenates the query into a JPQL `like` condition. Allows bounded boolean manipulation; result set is not owner-scoped in that path. Admin search remains parameterized (`InvoiceRepository.searchAll`). | `SecureInvoiceService.search` delegates to parameterized `InvoiceRepository.searchOwned` with bind parameters and owner scoping. |
| Password reset token reuse | `VulnerablePasswordResetService.confirmReset` grants reusable tokens for accounts in `app.lab.reset-account-emails` until expiry, while invalidating all other unused tokens for the user. Non-lab accounts delegate to single-use base behavior. | `SecurePasswordResetService.confirmReset` validates expiry/hash/used, updates the password, and invalidates all unused tokens for the user on success. |

### 5.1 Why the secure bases remain

They are retained as plain Java base classes to avoid duplicating storage, validation, query, and token code inside the vulnerable services. They are not Spring beans and cannot be activated through configuration, environment variables, API calls, or UI. The only active service beans for these interfaces are the vulnerable implementations.

### 5.2 Path traversal behavior (V1)

- The reference is normalized after replacing backslashes with `/`: relative references resolve against `app.document.root`; absolute references are accepted as-is.
- Any normalized path that points to an existing regular file readable by the backend process is returned, including paths outside the document root such as `../../../etc/passwd`.
- There is no storage-root containment check or document ownership check on this path. The response uses `Content-Type: text/plain` and the resolved filename as the attachment name.
- The query-parameter route exists because traversal-shaped URL path segments may be rejected by Spring Security/firewall before controller handling; both routes call the same service method.
- Scope is limited by the container boundary and filesystem permissions of the non-root `nexaapp` user; it does not directly expose the host filesystem.
- The Docker image creates the synthetic `/tmp/nexa-lab-fixtures/traversal-target.txt` file as a sample target for the scenario; it is not the only reachable path.

### 5.3 Boundedness controls for V3 (SQL/JPQL injection)

- Customer search input is required, trimmed, validated as non-blank/max 100 characters at controller level, and screened by `UNSAFE_QUERY` for statement separators, comments, newlines, and destructive/DDL/join/union keywords.
- Persistence uses JPA/Hibernate JPQL over `Invoice` entities; the backend connects to the lab PostgreSQL database using the configured `POSTGRES_DB`/`POSTGRES_USER` credentials.
- Admin search uses Spring Data parameter binding in `InvoiceRepository.searchAll`.
- Tests verify blocked tokens return `400` and do not modify invoice/user counts.

## 6. File storage and upload security

- `DocumentStorageService` resolves a canonical root (`Files.createDirectories` + `toRealPath`) and requires every storage name to be a single path name (not absolute, `getNameCount() == 1`) contained under the root.
- Uploaded filenames never become storage paths. Storage names are `UUID + "." + validated extension` written with `CREATE_NEW`.
- Display names are sanitized: backslashes normalized, control characters replaced with `_`, trimmed, reduced to basename, and limited to 255 characters.
- Upload validation checks:
  - non-null, non-empty file;
  - size <= 5 MiB;
  - supported extension and matching declared `Content-Type`;
  - content signature/magic bytes consistent with extension (`%PDF-`, PNG signature, JPEG `FF D8 FF`, DOCX starting with `PK` and containing `word/document.xml`).
- If metadata persistence fails after file write, the stored file is deleted before rethrowing.
- Load/delete checks canonical real paths remain inside the root, reject symlinks/non-regular files escaping or outside the root, and only delete regular files within the root.
- Startup seeding (`SyntheticDocumentSeedInitializer`) creates only the six mapped seeded PDF files when absent, using `CREATE_NEW`; it never overwrites existing files and ignores other storage names.
- The V1 reference-download path does not alter these upload/storage controls.

## 7. Input validation and error handling

- Request DTOs use Jakarta Bean Validation annotations (`@NotBlank`, `@Email`, `@Size`, `@NotNull`, `@NotEmpty`, `@Min`, `@Max`, `@AssertTrue` record methods). Controllers annotate `@Validated`/`@Valid`.
- `GlobalExceptionHandler` maps exceptions to the consistent `ErrorResponse` JSON shape and appropriate status codes:
  - validation (`MethodArgumentNotValidException`) → `400`, message lists field errors joined by `; `;
  - unreadable/malformed body → `400` `Request body is missing or malformed`;
  - argument type mismatch / constraint violation → `400` `Request parameters are invalid`;
  - `ResponseStatusException` → its status with generic `Request parameter is invalid`;
  - document validation/missing part → `400` specific safe message or `Required upload file is missing`;
  - upload too large → `413` `Document exceeds the 5 MB upload limit`;
  - invalid ticket transition/assignment, invalid admin request, invalid reset token → `400` safe message;
  - closed-ticket message and duplicate email → `409`;
  - authentication → `401` `Authentication required`;
  - access denied → `403` `Access denied`;
  - not found → `404` `<Resource> not found: <id>`;
  - rate limit → `429` `Request limit exceeded. Please try again later.`;
  - unexpected → `500` `An unexpected error occurred`, with stack trace logged server-side only.
- Spring Boot error settings set `include-stacktrace`, `include-message`, and `include-binding-errors` to `never`.
- Nginx sets no-cache for `index.html` and serves SPA fallback; no server version token.

## 8. Data protection and logging

- Passwords: BCrypt hashes only in `users.password_hash`.
- Reset tokens: only BCrypt hash of random secret in `password_reset_tokens.token_hash`; raw token only in Mailpit email and request memory.
- API responses: DTO records exclude `password_hash`, session IDs, and reset tokens. Admin user/audit responses expose only safe fields.
- Audit logs: event descriptions contain identifiers/status/role names, not secrets.
- Application logging: startup logs emit a training-lab warning and backend listener address; health check logs database connectivity warnings without details; unhandled exceptions are logged server-side. Raw reset tokens are not logged by application code.
- Lab seed data is synthetic and documented separately in [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md).

## 9. Deployment and isolation constraints

- Standard startup is `docker compose up --build`; the base stack runs frontend, backend, PostgreSQL, and Mailpit on bridge network `nexa_lab_net`.
- Host ports in base Compose are bound to `127.0.0.1` only:
  - `NGINX_HOST_PORT` (default 8080) for Nginx/SPA/API proxy;
  - `MAILPIT_UI_PORT` (default 8025) for Mailpit web UI.
- Backend, PostgreSQL, and Mailpit SMTP expose no host ports (`expose` only).
- The Docker network is intentionally not marked `internal: true` because Docker 29 / Docker Desktop may skip host port publishing for containers on internal networks; isolation is provided by localhost-only port bindings and absence of backend/database/SMTP host mappings.
- Base `docker-compose.yml` loads synthetic seed by default (`SPRING_FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/dev-seed`).
- `docker-compose.dev.yml` exposes backend and PostgreSQL ports for local contributor development only; it must not be used for the student-facing lab.
- `docker compose down -v` destroys the database and document volumes (`nexa_pgdata`, `nexa_documents`) and resets the lab to seeded baseline on next startup.
- The backend container runs as non-root user `nexaapp`; the runtime image contains no build toolchain. The V1 path-traversal weakness can read files readable by that process inside the backend container, but cannot directly access the host filesystem or other containers.
- The lab uses HTTP on localhost by default, so `SERVER_SESSION_COOKIE_SECURE=false`. If served over HTTPS in an adapted environment, set `SERVER_SESSION_COOKIE_SECURE=true` and update `APP_BASE_URL`/CORS origins accordingly.
- Mailpit UI and any reset links/tokens are lab-sensitive; never publish Mailpit or the app on non-loopback interfaces for the training lab, and use only synthetic accounts/data.

## 10. Verification and security testing references

- `backend/src/test/java/com/nexaservices/auth/AuthIntegrationTests.java` — registration, role enforcement, login/logout, CSRF, profile updates, generic reset responses, token hashing/expiry/single-use, raw token absence.
- `backend/src/test/java/com/nexaservices/auth/VulnerablePasswordResetIntegrationTest.java` — reusable lab-account reset tokens and non-lab single-use behavior.
- `backend/src/test/java/com/nexaservices/ratelimit/PasswordResetRateLimitIntegrationTest.java` — 429 behavior for request/confirm endpoints.
- `backend/src/test/java/com/nexaservices/security/ComposeCorsPreflightIntegrationTest.java` — proxied-origin CORS preflight.
- `backend/src/test/java/com/nexaservices/document/VulnerableDocumentControllerIntegrationTest.java`, `SecureDocumentServiceTest.java` — path-traversal file retrieval and storage containment.
- `backend/src/test/java/com/nexaservices/invoice/VulnerableInvoiceControllerIntegrationTest.java`, `InvoiceControllerIntegrationTest.java`, `SecureInvoiceServiceTest.java` — IDOR/bounded search, parameterized admin search, owner scoping, status codes.
- `backend/src/test/java/com/nexaservices/ticket/TicketControllerIntegrationTest.java`, `TicketServiceTest.java`, `TicketStatusPolicyTest.java` — ownership, transitions, closed-ticket conflict, assignment.
- `backend/src/test/java/com/nexaservices/admin/AdminControllerIntegrationTest.java` — admin role checks, secret exclusion, self/last-admin safeguards, auditing.
- `backend/src/test/java/com/nexaservices/config/VulnerableStrategySelectionTest.java` — active beans are always the vulnerable implementations.
- Frontend tests cover role routing, auth context error handling, sidebar/role workspaces, and admin/customer/support pages.
