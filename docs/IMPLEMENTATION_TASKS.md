# Nexa Services — Implementation Task List

Each phase ends with a stop-and-review. Do not begin the next phase until the previous one is approved.

After every phase report:
- Files created or modified.
- Architectural decisions made.
- Commands executed and their actual output.
- Build and test results.
- Known issues or unresolved assumptions.

---

## Phase 0 — Pre-implementation design (current phase)

- [x] Update all four steering files.
- [x] Write `docs/REQUIREMENTS.md`.
- [x] Write `docs/TECHNICAL_DESIGN.md`.
- [x] Write `docs/DATABASE_SCHEMA.md`.
- [x] Write `docs/PERMISSION_MATRIX.md`.
- [x] Write `docs/VULNERABILITY_SCENARIOS.md`.
- [x] Write `docs/DOCKER_NETWORK.md`.
- [x] Write `docs/DEPENDENCY_COMPATIBILITY.md`.
- [x] Write `docs/IMPLEMENTATION_TASKS.md` (this file).
- [ ] **STOP — await user review and approval.**

---

## Phase 1 — Project scaffolding

- [ ] Create `backend/` Maven project with Spring Boot 4.2.x.
  - Verify Spring Boot version and BOM.
  - Add all managed dependencies (web, security, data-jpa, validation, flyway, postgresql, test).
  - Add `application.yml` with environment-variable-driven configuration.
  - Create `AppMode` enum and `AppModeConfig`.
  - Create `StartupValidator`.
  - Create the feature-oriented package structure (empty placeholder classes).
- [ ] Create `frontend/` Vite + React + TypeScript project.
  - Install Axios, React Router, TanStack Query, React Hook Form, Zod.
  - Create `src/services/axios.ts` with CSRF header configuration.
  - Set up Vite proxy for `/api/v1`.
  - Create the folder structure (`services/`, `hooks/`, `components/`, `pages/`, `router/`, `types/`).
- [ ] Create `docker-compose.yml` and `docker-compose.dev.yml`.
  - Define `nginx`, `backend`, `postgres` services.
  - Configure `nexa_lab_net` network with no host ports on `backend` and `postgres`.
  - Define named volumes.
- [ ] Create `infra/nginx/nginx.conf`.
- [ ] Create `.env.example` (no real secrets).
- [ ] Update `README.md` with setup and run instructions.
- [ ] **Run:** `mvn clean verify` on backend; `npm run build` on frontend.
- [ ] **STOP — await user review.**

---

## Phase 2 — Database schema and seed data

- [ ] Write Flyway migrations V1–V7 (schema + roles).
- [ ] Write Flyway seed migration V8 for the lab environment.
  - 5 customer accounts (with invoices and documents).
  - 2 support-agent accounts.
  - 1 admin account.
  - Invoices distributed across customers (enough for IDOR and SQLi tests).
  - Documents in the lab storage volume.
  - Support tickets with various statuses.
- [ ] Write `docs/CREDENTIALS.md` with synthetic lab credentials.
- [ ] Configure `spring.flyway.locations` for lab vs. production.
- [ ] **Run:** `mvn flyway:migrate` against a local PostgreSQL container; verify schema and seed data.
- [ ] **STOP — await user review.**

---

## Phase 3 — Authentication and user management

- [ ] Implement `User`, `Role`, `UserRole` JPA entities and repositories.
- [ ] Implement `AppUserDetailsService`.
- [ ] Implement `SecurityConfig` (session, cookie, CSRF, role-based access rules).
- [ ] Implement `AuthController` and `AuthService`:
  - Register (CUSTOMER only).
  - Login (session creation, ID regeneration).
  - Logout (session invalidation).
- [ ] Implement `UserController` and `UserService` for profile read/update.
- [ ] Implement `AdminController` user-management endpoints.
- [ ] Write tests: register, login, logout, profile update, role restrictions.
- [ ] **Run:** `mvn test`; report results.
- [ ] **STOP — await user review.**

---

## Phase 4 — Password reset (Scenario 4)

- [ ] Implement `PasswordResetToken` entity and repository.
- [ ] Implement `PasswordResetService` interface.
- [ ] Implement `SecurePasswordResetService` (hash, expiry, single-use, rate limit).
- [ ] Implement `VulnerablePasswordResetService` (plain token, no expiry, no invalidation).
- [ ] Configure Spring conditional selection via `AppMode`.
- [ ] Update `AuthController` with reset request and confirm endpoints.
- [ ] Write tests for both implementations (see `VULNERABILITY_SCENARIOS.md` §4).
- [ ] **Run:** `mvn test`; report results.
- [ ] **STOP — await user review.**

---

## Phase 5 — Invoice management (Scenarios 2 and 3)

- [ ] Implement `Invoice` entity and repository.
- [ ] Implement `InvoiceService` interface.
- [ ] Implement `SecureInvoiceService`:
  - `getById`: ownership check.
  - `search`: parameterised JPQL.
  - `listOwn`.
- [ ] Implement `VulnerableInvoiceService`:
  - `getById`: no ownership check (Scenario 2 — IDOR).
  - `search`: string-concatenated JPQL (Scenario 3 — SQLi).
- [ ] Implement `InvoiceController`.
- [ ] Implement admin invoice endpoints in `AdminController`.
- [ ] Write tests for both implementations (see `VULNERABILITY_SCENARIOS.md` §2 and §3).
- [ ] **Run:** `mvn test`; report results.
- [ ] Update `docs/API.md`.
- [ ] **STOP — await user review.**

---

## Phase 6 — Document management (Scenario 1)

- [ ] Implement `Document` entity and repository.
- [ ] Implement `DocumentService` interface.
- [ ] Implement `SecureDocumentService`:
  - UUID lookup → `storage_path` → normalise → boundary check → stream file.
- [ ] Implement `VulnerableDocumentService`:
  - Use raw user input as file path (Scenario 1 — Path Traversal).
- [ ] Implement `DocumentController`.
- [ ] Implement admin document upload endpoint in `AdminController`.
- [ ] Populate synthetic lab files in the Docker volume (via seed data or Dockerfile COPY).
- [ ] Write tests for both implementations (see `VULNERABILITY_SCENARIOS.md` §1).
- [ ] **Run:** `mvn test`; report results.
- [ ] Update `docs/API.md`.
- [ ] **STOP — await user review.**

---

## Phase 7 — Support tickets and messaging

- [ ] Implement `Ticket`, `TicketMessage` entities and repositories.
- [ ] Implement `TicketService`:
  - Customer: create ticket, list own tickets, view own ticket, post message.
  - Agent: view queue, view any ticket, reply, update status.
  - Admin: full access.
- [ ] Implement `TicketController` and `AgentController`.
- [ ] Write tests: ownership, role boundaries.
- [ ] **Run:** `mvn test`; report results.
- [ ] Update `docs/API.md`.
- [ ] **STOP — await user review.**

---

## Phase 8 — Audit log and admin dashboard

- [ ] Implement `AuditEvent` entity and repository.
- [ ] Implement `AuditService` with event recording for key actions (login, logout, password reset, document download).
- [ ] Implement admin dashboard aggregate statistics endpoint.
- [ ] Implement admin audit log endpoint (paginated).
- [ ] Write tests.
- [ ] **Run:** `mvn test`; report results.
- [ ] Update `docs/API.md`.
- [ ] **STOP — await user review.**

---

## Phase 9 — React frontend

- [ ] Implement authentication pages (login, register, password reset).
- [ ] Implement customer dashboard (invoices, documents, tickets).
- [ ] Implement support-agent dashboard (ticket queue, ticket detail).
- [ ] Implement admin dashboard (users, invoices, documents, tickets, audit log).
- [ ] Wire all Axios service calls, TanStack Query hooks, React Hook Form + Zod schemas.
- [ ] Handle loading, empty, success, and error states throughout.
- [ ] **Run:** `npm run build`; `npm run lint`; report results.
- [ ] **STOP — await user review.**

---

## Phase 10 — Docker Compose and end-to-end integration

- [ ] Finalise `docker-compose.yml` for lab deployment.
- [ ] Finalise `infra/nginx/nginx.conf`.
- [ ] Build Docker images; run `docker compose up`.
- [ ] Execute end-to-end smoke tests against the composed stack.
- [ ] Verify PostgreSQL is not reachable from outside the Docker network.
- [ ] Verify vulnerable mode behaves as specified for each scenario.
- [ ] Verify secure mode blocks each scenario.
- [ ] Update `README.md` with lab deployment instructions.
- [ ] Update `docs/INSTRUCTOR_GUIDE.md`.
- [ ] **STOP — await user review.**

---

## Phase 11 — Security review and final checks

- [ ] Review every security-sensitive diff in the four scenario implementations.
- [ ] Confirm no additional vulnerabilities were introduced outside the four scenarios.
- [ ] Confirm seed data contains no real credentials or personal data.
- [ ] Confirm `docs/CREDENTIALS.md` is in `.gitignore`.
- [ ] Run full test suite; all tests must pass.
- [ ] Review `docs/API.md` for completeness.
- [ ] **STOP — final review before lab handoff.**
