# Software Requirements Specification (SRS)

## 1. Document purpose

This document defines the product scope, functional requirements, non-functional requirements, and acceptance criteria for **Nexa Services**, a fictional small-business service management application delivered as a deliberately vulnerable, self-contained Docker Compose cybersecurity training lab.

The requirements below are derived from the implemented backend, frontend, database migrations, Docker Compose configuration, and automated tests in this repository.

## 2. Product scope

### 2.1 In scope

Nexa Services provides a realistic SaaS-style web application for authorized web-application security training. The product includes:

- Customer self-registration, login, logout, profile viewing/updating, and password reset.
- Role-based workspaces for `CUSTOMER`, `SUPPORT_AGENT`, and `ADMIN` users.
- Customer invoice listing, status filtering, search, and invoice detail.
- Admin invoice listing, search, and detail across all customers.
- Customer document listing, metadata viewing, upload, download, and deletion.
- Admin document upload for a specified owner, metadata viewing, and deletion.
- Customer support tickets with message threads.
- Support-agent workflow for assigned tickets: viewing, replying, and status transitions.
- Admin ticket oversight: viewing, assigning a support agent, and permitted status changes.
- Admin user management: user listing/detail, account enable/disable, and role replacement.
- Admin dashboard aggregates and audit-log viewing.
- Automatic schema creation through Flyway migrations and automatic loading of synthetic seed data on a fresh Docker Compose deployment.
- Exactly four always-enabled training weakness categories (see [SECURITY_DESIGN.md](SECURITY_DESIGN.md)).
- Localhost-bound web entry point and Mailpit inbox for lab email delivery.

### 2.2 Out of scope

- Production deployment hardening, high availability, horizontal scaling, or multi-replica state coordination.
- Real payment processing, real invoicing integrations, real customer data, or real email delivery.
- Public internet exposure or use against non-lab systems.
- Security-mode switching (`APP_MODE` or any secure/vulnerable toggle or activation endpoint).
- Additional intentional vulnerability categories beyond the four documented scenarios.
- Mobile native applications, offline mode, or external identity providers.

## 3. Operating context and assumptions

- The standard startup path is `docker compose up --build`; local Java, Maven, Node.js, and PostgreSQL installations are not required.
- The stack consists of `frontend` (Nginx), `backend` (Spring Boot), `postgres` (PostgreSQL 16), and `mailpit`.
- All services run on a private Docker bridge network (`nexa_lab_net`). Only the frontend and Mailpit UI publish host ports, bound to `127.0.0.1`.
- The backend always runs the deliberately vulnerable training service implementations. Secure-style base classes exist only as non-bean code inherited/shared by the active implementations.
- All accounts and data are synthetic. Mailpit captures outbound lab email on the internal SMTP port.
- The application is a browser single-page application using same-origin `/api/v1` requests through Nginx.

## 4. Functional requirements

### 4.1 Authentication, session, and account

| ID | Requirement |
|---|---|
| FR-AUTH-01 | A visitor can register a new account with first name, last name, email, password, and optional phone number. New accounts always receive the `CUSTOMER` role. Client-supplied role or authority fields are ignored. |
| FR-AUTH-02 | Email addresses are normalized to trimmed lowercase and must be unique case-insensitively. Duplicate registration returns `409 Conflict`. |
| FR-AUTH-03 | Passwords are stored only as BCrypt hashes. Registration passwords must be 12-72 characters. |
| FR-AUTH-04 | Successful registration creates an authenticated server-side session and returns `201 Created` with the user's profile. |
| FR-AUTH-05 | A user can log in with email and password. Successful login creates a persistent server-side session using session-fixation protection and returns the profile. Invalid credentials return a generic `401 Unauthorized`. |
| FR-AUTH-06 | A user can log out. Logout invalidates the server-side session and expires the `JSESSIONID` cookie. |
| FR-AUTH-07 | An authenticated user can view and update their own first name, last name, and phone number. Email and roles cannot be changed through profile update. |
| FR-AUTH-08 | A public password-reset request endpoint accepts an email address and always returns the same generic `202 Accepted` response, whether or not an account exists. |
| FR-AUTH-09 | For an existing account, a password-reset request invalidates prior unused tokens, creates a time-limited reset token stored as a hash, and emails a reset link through the configured SMTP server (Mailpit in the lab). |
| FR-AUTH-10 | A public password-reset confirmation endpoint accepts a token and a new password (12-72 characters). Valid tokens update the account password; expired, tampered, or single-use tokens are rejected with `400 Bad Request`. |
| FR-AUTH-11 | For the exact configured synthetic lab accounts (`app.lab.reset-account-emails` / `APP_LAB_RESET_ACCOUNTS`), a valid reset token remains reusable until expiry so the token-reuse training scenario can be exercised. Other accounts retain single-use token behavior. |
| FR-AUTH-12 | Raw reset tokens are never returned in API responses or ordinary application logs. The reset email link is the only channel that carries the raw token. |
| FR-AUTH-13 | Password-reset request and confirm endpoints are rate-limited per client address with configurable capacities and refill periods. Exceeded limits return `429 Too Many Requests`. |

### 4.2 Invoices

| ID | Requirement |
|---|---|
| FR-INV-01 | A customer can list their own invoices with pagination (`page` zero-based, `size` 1-100, default `20`) and optional `status` filter (`DRAFT`, `ISSUED`, `PAID`, `OVERDUE`). Results are sorted by creation time descending. |
| FR-INV-02 | A customer can search their invoices using a required query string `q` (non-blank, max 100 characters) and optional `status` filter. In the baseline contract, search matches reference or description case-insensitively and is intended to be owner-scoped. |
| FR-INV-03 | A customer can retrieve an invoice by UUID. Missing invoices return `404 Not Found`. |
| FR-INV-04 | In the active lab implementation, a customer's invoice detail lookup does not enforce invoice ownership before returning an existing invoice, realizing the intended IDOR training scenario. |
| FR-INV-05 | In the active lab implementation, customer invoice search builds dynamic query text from the validated search input, allowing bounded boolean query manipulation, while destructive/multi-statement keywords and control characters are rejected with `400 Bad Request`. Admin search remains parameterized. |
| FR-INV-06 | An admin can list all invoices, filter by status, search across all customers, and retrieve any existing invoice. Admin invoice endpoints are restricted to `ADMIN`. |
| FR-INV-07 | Support agents and other non-customer roles cannot access customer invoice endpoints; non-admin roles cannot access admin invoice endpoints. |

### 4.3 Documents

| ID | Requirement |
|---|---|
| FR-DOC-01 | A customer can list their own document metadata with pagination, sorted by creation time descending. |
| FR-DOC-02 | A customer can retrieve metadata for an owned document and download an owned document by UUID reference. Access to another customer's document is denied with `403 Forbidden`; missing documents return `404 Not Found`. |
| FR-DOC-03 | Document downloads are available through a UUID reference path route and a query-parameter route (`GET /api/v1/documents/download?reference=...`). Both routes delegate to the document service's reference download method. |
| FR-DOC-04 | In the active lab implementation, the download-by-reference method resolves a non-blank reference relative to the configured document root (or accepts an absolute path) and normalizes it without containment or ownership checks. If the resolved path is an existing regular file readable by the backend process, its content is returned; otherwise normal UUID/reference handling looks up the document and enforces ownership. This can reach files readable inside the backend container, such as `../../../etc/passwd`. |
| FR-DOC-05 | A customer can upload a document. Uploads are `multipart/form-data`, limited to 5 MiB, and allow only PDF, PNG, JPEG/JPG, and DOCX files whose filename extension, declared content type, and file signature/content are consistent. |
| FR-DOC-06 | Document storage filenames are server-generated UUID-based names under the configured document root (`APP_DOCUMENT_ROOT`). Client filenames and identifiers never determine storage paths. Display names are sanitized to a safe basename of at most 255 characters. |
| FR-DOC-07 | A customer can delete an owned document; the stored file and metadata record are removed. |
| FR-DOC-08 | An admin can upload a document on behalf of an existing owner (`ownerId`), view metadata for any document, and delete any document and its stored file. Admin document endpoints are restricted to `ADMIN`. |
| FR-DOC-09 | On startup, the application ensures physical synthetic document files exist for seeded document records when they are absent, without overwriting existing files. |

### 4.4 Support tickets

| ID | Requirement |
|---|---|
| FR-TKT-01 | A customer can create a support ticket with a non-blank subject of at most 255 characters. New tickets start in `OPEN` status and are created in `OPEN` state with the authenticated customer as owner. |
| FR-TKT-02 | A customer can list their own tickets (paginated, sorted by update time descending), view an owned ticket's details and messages, and post messages to an owned ticket. |
| FR-TKT-03 | A support agent can list only tickets assigned to them, view details/messages for those tickets, post messages, and update status according to allowed transitions. |
| FR-TKT-04 | Ticket status transitions follow: `OPEN -> IN_PROGRESS`; `IN_PROGRESS -> RESOLVED`; `RESOLVED -> IN_PROGRESS`; and `RESOLVED -> CLOSED` for admins only. Same-status updates are accepted as no-ops. Closed tickets cannot change status or receive messages. |
| FR-TKT-05 | An admin can list and view all tickets, assign a ticket to a user who has the `SUPPORT_AGENT` role, and update status using permitted transitions (including closing resolved tickets). |
| FR-TKT-06 | Ticket and message content is validated and trimmed. Posting a message to a closed ticket returns `409 Conflict`. Invalid assignments or transitions return `400 Bad Request`. |
| FR-TKT-07 | Ticket creation, message posting, status changes, and admin assignment produce audit-log records. |

### 4.5 Administration and audit

| ID | Requirement |
|---|---|
| FR-ADM-01 | An admin can view aggregate dashboard counts for users by state and role, invoices by status, documents, and tickets by status. |
| FR-ADM-02 | An admin can list users (paginated, sorted by email ascending) and view any user's account details. Responses never include password hashes, session identifiers, or reset tokens. |
| FR-ADM-03 | An admin can enable or disable an account. An admin cannot deactivate their own account, and at least one active administrator must remain. |
| FR-ADM-04 | An admin can replace a user's roles with any non-empty subset of `CUSTOMER`, `SUPPORT_AGENT`, and `ADMIN`. An admin cannot remove their own `ADMIN` role, and at least one active administrator must remain. Unknown roles are rejected. |
| FR-ADM-05 | An admin can view audit logs paginated and ordered newest first. Audit records contain actor, event type, description, optional IP address, and creation timestamp, and never contain secrets or raw reset tokens. |
| FR-ADM-06 | Administrative endpoints are restricted to `ADMIN`; customers and support agents receive `403 Forbidden`. |
| FR-ADM-07 | Account status changes and role changes are recorded in the audit log. |

### 4.6 Platform, deployment, and lab operation

| ID | Requirement |
|---|---|
| FR-PLAT-01 | `docker compose up --build` starts frontend, backend, PostgreSQL, and Mailpit with health checks and startup ordering. |
| FR-PLAT-02 | A fresh deployment loads Flyway schema migrations plus the repeatable synthetic seed location and creates synthetic document files automatically. |
| FR-PLAT-03 | The seed is idempotent for stable IDs and does not overwrite seeded user passwords on re-run. |
| FR-PLAT-04 | Only `127.0.0.1:${NGINX_HOST_PORT:-8080}` (frontend) and `127.0.0.1:${MAILPIT_UI_PORT:-8025}` (Mailpit UI) are published. Backend, PostgreSQL, and Mailpit SMTP are internal-only. |
| FR-PLAT-05 | The public health endpoint `GET /api/v1/health` reports application/database status (`UP`/`DOWN`) without disclosing deployment mode or sensitive details. |
| FR-PLAT-06 | `docker compose down -v` removes database and document volumes; a subsequent `docker compose up --build` restores the seeded baseline. |
| FR-PLAT-07 | There is no `APP_MODE`, secure/vulnerable switch, or activation endpoint/UI. The four vulnerable implementations are always active. |

### 4.7 Frontend application

| ID | Requirement |
|---|---|
| FR-UI-01 | The SPA provides public pages for landing, login, registration, forgot password, and reset password. |
| FR-UI-02 | The SPA bootstraps a CSRF cookie through `GET /api/v1/health` and sends the `X-XSRF-TOKEN` header on state-changing requests. Multipart uploads are sent without overriding the browser-managed multipart content type. |
| FR-UI-03 | The SPA enforces role-specific route shells for `/customer/*`, `/support/*`, and `/admin/*` as UX guidance, redirecting authenticated users to a workspace for their roles and unauthenticated users to login. |
| FR-UI-04 | Role-aware navigation exposes customer (overview, profile, invoices, documents, support), support-agent (dashboard, assigned tickets), and admin (dashboard, users, tickets, settings) sections. |
| FR-UI-05 | Shared API error handling refreshes auth state on `401` and displays user-friendly messages for `401`, `403`, and server-returned errors without relying on frontend guards for security. |

## 5. Non-functional requirements

| ID | Category | Requirement |
|---|---|---|
| NFR-01 | Security (lab model) | Vulnerabilities must remain limited to the four documented training scenarios and their documented boundaries; no additional destructive weakness or host-level escape may be introduced. |
| NFR-02 | Isolation | Published ports bind to `127.0.0.1` only. Backend, PostgreSQL, and Mailpit SMTP must have no host-published ports in the base Compose stack. |
| NFR-03 | Session security | Authentication uses server-side HTTP sessions with `JSESSIONID` (`HttpOnly`, `SameSite=Strict`, configurable `Secure`, 30-minute timeout). Session fixation protection changes the session ID on authentication, and logout invalidates the session. |
| NFR-04 | CSRF protection | All cookie-authenticated state-changing requests require a matching `XSRF-TOKEN` cookie / `X-XSRF-TOKEN` header pair. Missing or invalid CSRF tokens are rejected with `403`. |
| NFR-05 | Authorization | Backend `@PreAuthorize`/security rules and service ownership checks are authoritative. Frontend route guards are UX-only. |
| NFR-06 | Input validation and errors | Request bodies/parameters are validated at the API boundary. Error responses use a consistent JSON shape with appropriate HTTP status codes and must not expose stack traces, SQL, secrets, raw tokens, or internal details. |
| NFR-07 | Secret handling | Raw password-reset tokens must not appear in API responses or ordinary logs. Passwords are stored as BCrypt hashes. Audit logs contain no passwords, hashes, session IDs, or raw tokens. |
| NFR-08 | File safety | Document storage paths are server-generated and constrained under the configured document root. Normal upload/load/delete operations reject paths outside the root and symlinks resolving outside the root; the intentional V1 reference-download path is the documented exception. |
| NFR-09 | Rate limiting | Password-reset request and confirm endpoints are protected by an in-memory Bucket4j limiter keyed by client address/endpoint with configurable `app.rate-limit.*` capacity/refill properties. |
| NFR-10 | Reliability and readiness | Compose services define health checks and dependencies so the frontend waits for a healthy backend and the backend waits for healthy PostgreSQL and Mailpit. |
| NFR-11 | Data integrity | Database constraints enforce allowed role names, invoice status/amount rules, ticket status, non-empty display/subject/body fields, UUID primary keys, and foreign keys. Money uses `NUMERIC(12,2)`/`BigDecimal`. |
| NFR-12 | Seeding and reset | Synthetic data is deterministic and idempotent; full reset is achieved through volume removal (`docker compose down -v`). |
| NFR-13 | Operability | A simple public health endpoint reports database connectivity; container logs and Mailpit UI support lab operation; startup logs display a training-lab warning without exposing weakness details through HTTP. |
| NFR-14 | Maintainability | Backend is layered by feature package with DTO responses, thin controllers, service-layer rules, and Flyway-owned schema. Frontend separates routing, providers, services, pages, and shared components. |
| NFR-15 | Verification | Backend has JUnit/Spring Boot integration and unit tests; frontend has Vitest/Testing Library tests and lint/type-check/build scripts. Changes are verified with documented commands. |
| NFR-16 | Compatibility | Backend targets Java 25 and Spring Boot 4.x; frontend targets React 19 and TypeScript; PostgreSQL 16 is used in Compose. The supported lab runtime path requires only Git and Docker Compose. |

## 6. Acceptance criteria

The following criteria are testable against the implementation and existing test suites.

### 6.1 Platform and deployment

- [ ] **AC-01:** `docker compose up --build` starts `frontend`, `backend`, `postgres`, and `mailpit`, with healthy status and dependency ordering.
- [ ] **AC-02:** Only frontend (`127.0.0.1:${NGINX_HOST_PORT:-8080}`) and Mailpit UI (`127.0.0.1:${MAILPIT_UI_PORT:-8025}`) publish host ports; backend, PostgreSQL, and Mailpit SMTP expose only internally.
- [ ] **AC-03:** A fresh stack loads all migrations and seeds 3 customers, 2 support agents, 1 admin, 9 invoices, 6 documents, 6 tickets, and 12 messages; seeded document files exist.
- [ ] **AC-04:** `docker compose down -v` followed by `docker compose up --build` returns the lab to the seeded baseline.
- [ ] **AC-05:** No `APP_MODE` or runtime mode switch exists; `VulnerableStrategySelectionTest` confirms the active `DocumentService`, `InvoiceService`, and `PasswordResetService` beans are the `Vulnerable*` implementations.

### 6.2 Authentication and account

- [ ] **AC-06:** Registration accepts valid input, rejects duplicate emails case-insensitively with `409`, hashes the password, assigns only `CUSTOMER`, and establishes an authenticated session (`201`). Ignored client role fields are not granted.
- [ ] **AC-07:** Login succeeds with valid credentials (`200`) and rejects incorrect credentials or unknown email with generic `401` and message `Authentication required`.
- [ ] **AC-08:** Logout returns `204`, expires the `JSESSIONID` cookie, and subsequent requests with that session receive `401`.
- [ ] **AC-09:** State-changing requests without CSRF fail (`403`); requests with the `XSRF-TOKEN` cookie and matching `X-XSRF-TOKEN` header succeed.
- [ ] **AC-10:** `PUT /api/v1/users/me` updates only first name, last name, and phone; attempts to change email/roles are ignored.
- [ ] **AC-11:** Password-reset request returns identical generic `202` bodies for known and unknown accounts and never contains a token; reset email contains the link.
- [ ] **AC-12:** A non-lab account's reset token succeeds once (`200`) and is rejected on reuse (`400`). Expired or tampered tokens are rejected. For configured lab accounts, a valid token can be reused until expiry.
- [ ] **AC-13:** Exceeding configured reset request/confirm capacity returns `429` with the standard error structure.

### 6.3 Invoices

- [ ] **AC-14:** Customer invoice list is owner-scoped, status-filterable, paginated, and sorted by creation time descending; invalid `status`, `page`, or `size` returns `400`.
- [ ] **AC-15:** Customer search rejects blank or over-100-character `q` (`400`) and rejects destructive/blocked query tokens (`400`) without modifying data. Normal matching is case-insensitive over reference/description.
- [ ] **AC-16:** In the active lab implementation, a customer can retrieve another customer's existing invoice by UUID (`200`) and injected customer search can return invoices beyond the caller's ownership, while a missing invoice returns `404`.
- [ ] **AC-17:** Admin invoice list/search/detail cover all customers; customers and support agents receive `403` on admin invoice endpoints, and support agents receive `403` on customer invoice endpoints.
- [ ] **AC-18:** Invoice amounts remain decimal values matching stored `NUMERIC(12,2)` values in responses.

### 6.4 Documents

- [ ] **AC-19:** Customers can list and fetch metadata only for their own documents; another customer's document returns `403` and missing/invalid identifiers return `404`/`400` as applicable.
- [ ] **AC-20:** Customers can download owned files by UUID path/query reference; another customer's document returns `403`. The active lab implementation also allows relative traversal or absolute references to read any existing regular file readable by the backend process inside the backend container (for example `../../../etc/passwd`), while non-file references fall back to ownership-enforcing document lookup.
- [ ] **AC-21:** Valid PDF/PNG/JPEG/DOCX uploads return `201` and store the file under a server-generated UUID-based name; invalid extension/type/mismatch/missing files return `400`; files over 5 MiB return `413`.
- [ ] **AC-22:** Admin document upload accepts `ownerId`, stores metadata/file, and returns metadata (`201`); admin metadata/delete work for any document; non-admins receive `403` on admin document routes.
- [ ] **AC-23:** Deleting a document removes both metadata and stored file (`204`).

### 6.5 Tickets and admin

- [ ] **AC-24:** Customers create tickets (`201`), list/view/message only their own tickets; other tickets return `403`. Closed tickets reject new messages with `409`.
- [ ] **AC-25:** Support agents see/view/message/update status only for tickets assigned to them; unassigned or other agents' tickets return `403`; invalid transitions return `400`.
- [ ] **AC-26:** Admins list/view all tickets, assign only users with `SUPPORT_AGENT` role (`400` otherwise), apply permitted status changes including closing resolved tickets, and assignment/status changes are audited.
- [ ] **AC-27:** Admin dashboard returns current aggregate counts; admin users/detail endpoints omit password hashes, session IDs, and reset tokens; role/status updates enforce self/last-admin protections and are audited.
- [ ] **AC-28:** Admin audit endpoint returns newest-first audit entries; customers/agents receive `403` on all admin endpoints.

### 6.6 Error handling and frontend

- [ ] **AC-29:** Validation, malformed request, unsupported type, not-found, access-denied, rate-limit, and unexpected errors return the standard `ErrorResponse` shape (`status`, `error`, `message`, `timestamp`) without leaking internals.
- [ ] **AC-30:** Frontend routes render public auth pages and role workspaces; guards redirect anonymous users to login and role-mismatched users to their workspace; shared API handling distinguishes `401` and `403`.
- [ ] **AC-31:** Frontend verification succeeds: `npm run lint`, `npm run type-check`, `npm test`, `npm run build`.
- [ ] **AC-32:** Backend verification succeeds: `mvn test` (from `backend/`).
