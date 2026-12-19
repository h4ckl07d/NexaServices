# Nexa Services — Product Requirements

## Purpose

Nexa Services is a fictional small-business management SaaS platform built exclusively as a cybersecurity training target. Students conduct an authorised web-application penetration test and produce a professional report. The application must look and behave like a genuine commercial product; no hints, flags, or instructor notes may appear in the student-facing interface.

## Functional requirements

### Authentication and accounts

| ID | Requirement |
|---|---|
| AUTH-01 | Customers may self-register with an email address and password. |
| AUTH-02 | All users authenticate with email and password via a login form. |
| AUTH-03 | Passwords are hashed with BCrypt before storage. |
| AUTH-04 | Sessions are server-side; a session cookie is HTTP-only. |
| AUTH-05 | The session identifier is regenerated on successful login. |
| AUTH-06 | Sessions are invalidated on logout. |
| AUTH-07 | SUPPORT_AGENT and ADMIN accounts are provisioned through instructor seed data or admin setup only — not through public registration. |
| AUTH-08 | A password-reset flow exists for customers. |

### Customer features

| ID | Requirement |
|---|---|
| CUST-01 | A customer can view and update their own profile (name, contact details). |
| CUST-02 | A customer can view their own invoices. |
| CUST-03 | A customer can search their own invoices by reference or amount. |
| CUST-04 | A customer can download documents assigned to them. |
| CUST-05 | A customer can create a support ticket. |
| CUST-06 | A customer can view messages on their own tickets. |
| CUST-07 | A customer cannot access another customer's records. |

### Support-agent features

| ID | Requirement |
|---|---|
| SUPP-01 | A support agent can view the ticket queue. |
| SUPP-02 | A support agent can view and respond to individual tickets. |
| SUPP-03 | A support agent can update ticket status. |
| SUPP-04 | A support agent can view the minimum customer information needed to handle a ticket. |
| SUPP-05 | A support agent cannot access admin-only functions or modify customer credentials. |

### Administrator features

| ID | Requirement |
|---|---|
| ADMIN-01 | An admin can manage users and roles. |
| ADMIN-02 | An admin can view and manage all invoices. |
| ADMIN-03 | An admin can manage documents. |
| ADMIN-04 | An admin can view and manage all support tickets. |
| ADMIN-05 | An admin can access the administrative dashboard. |
| ADMIN-06 | An admin can view audit logs. |
| ADMIN-07 | An admin cannot bypass audit and security controls. |

## Vulnerability scenarios

Exactly four controlled training weaknesses exist. The application may not contain additional intentional vulnerabilities.

| # | Scenario | Feature area | Triggered by APP_MODE |
|---|---|---|---|
| V1 | Path Traversal | Document download | VULNERABLE |
| V2 | IDOR / Broken Access Control | Invoice retrieval | VULNERABLE |
| V3 | SQL Injection | Invoice search | VULNERABLE |
| V4 | Weak Password Reset — token reuse | Password recovery | VULNERABLE |

Full scenario specifications: `docs/VULNERABILITY_SCENARIOS.md`.

## Application mode

| Variable | Value | Effect |
|---|---|---|
| `APP_MODE` | `SECURE` (default) | All corrected implementations active. |
| `APP_MODE` | `VULNERABLE` | The four scoped weaknesses enabled. |

- Mode is read once at startup.
- No public API endpoint or UI control exposes or changes the mode.
- The active mode is logged at INFO level at startup.
- Startup validation must abort with a clear error message if `VULNERABLE` is set in an unsafe deployment configuration.

## Non-functional requirements

| ID | Requirement |
|---|---|
| NFR-01 | All API endpoints under `/api/v1` return consistent JSON error structures. |
| NFR-02 | Input validation occurs at the API boundary on the backend. |
| NFR-03 | CSRF protection is enabled for all cookie-authenticated state-changing endpoints. |
| NFR-04 | PostgreSQL is never reachable from the student network. |
| NFR-05 | No real credentials or secrets are stored in Git. |
| NFR-06 | All schema changes go through Flyway migrations. |
| NFR-07 | Seed data uses BCrypt-hashed passwords. |
| NFR-08 | The application uses Docker Compose for lab deployment. |
