# Nexa Services — Permission Matrix

Authorization is enforced at the backend service layer for every protected resource. The frontend enforces no security constraints; client-side route guards are UX only.

## Role definitions

| Role | Description | Provisioned by |
|---|---|---|
| `CUSTOMER` | End customer of the fictitious business | Self-registration |
| `SUPPORT_AGENT` | Handles customer support tickets | Instructor seed data or admin |
| `ADMIN` | Full platform administration | Instructor seed data |

## Endpoint permission matrix

### Authentication (public)

| Method | Path | Roles | Notes |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | CUSTOMER role only |
| POST | `/api/v1/auth/login` | Public | |
| POST | `/api/v1/auth/logout` | Authenticated | |
| POST | `/api/v1/auth/password-reset/request` | Public | |
| POST | `/api/v1/auth/password-reset/confirm` | Public | |

### Users / Profile

| Method | Path | Roles | Notes |
|---|---|---|---|
| GET | `/api/v1/users/me` | CUSTOMER, SUPPORT_AGENT, ADMIN | Own profile |
| PUT | `/api/v1/users/me` | CUSTOMER, SUPPORT_AGENT, ADMIN | Own profile only |
| GET | `/api/v1/admin/dashboard` | ADMIN | Aggregate statistics |
| GET | `/api/v1/admin/users` | ADMIN | Paginated user list |
| GET | `/api/v1/admin/users/{id}` | ADMIN | User profile and account state |
| PUT | `/api/v1/admin/users/{id}/status` | ADMIN | Activate/deactivate; self-deactivation and removal of the last active admin are blocked |
| PUT | `/api/v1/admin/users/{id}/roles` | ADMIN | Replace roles using the fixed role catalog; self-demotion and removal of the last active admin are blocked |

### Invoices

| Method | Path | Roles | Notes |
|---|---|---|---|
| GET | `/api/v1/invoices` | CUSTOMER | Own invoices only — ownership enforced server-side |
| GET | `/api/v1/invoices/{id}` | CUSTOMER | Own invoice only — **IDOR scenario** in VULNERABLE mode |
| GET | `/api/v1/invoices/search` | CUSTOMER | Own invoices; search param — **SQLi scenario** in VULNERABLE mode |
| GET | `/api/v1/admin/invoices` | ADMIN | All invoices |
| GET | `/api/v1/admin/invoices/{id}` | ADMIN | Any invoice |
| PUT | `/api/v1/admin/invoices/{id}` | ADMIN | |
| DELETE | `/api/v1/admin/invoices/{id}` | ADMIN | |

SUPPORT_AGENT has no invoice access beyond the customer context visible in a ticket.

### Documents

| Method | Path | Roles | Notes |
|---|---|---|---|
| GET | `/api/v1/documents` | CUSTOMER | Own documents only |
| GET | `/api/v1/documents/{id}/download` | CUSTOMER | Own document — **path traversal scenario** in VULNERABLE mode |
| POST | `/api/v1/admin/documents` | ADMIN | Upload document and assign to customer |
| DELETE | `/api/v1/admin/documents/{id}` | ADMIN | |

### Support tickets

| Method | Path | Roles | Notes |
|---|---|---|---|
| POST | `/api/v1/tickets` | CUSTOMER | Create own ticket |
| GET | `/api/v1/tickets` | CUSTOMER | Own tickets only |
| GET | `/api/v1/tickets/{id}` | CUSTOMER | Own ticket only |
| POST | `/api/v1/tickets/{id}/messages` | CUSTOMER | Own ticket only |
| GET | `/api/v1/agent/tickets` | SUPPORT_AGENT | Tickets assigned to the authenticated agent |
| GET | `/api/v1/agent/tickets/{id}` | SUPPORT_AGENT | Assigned ticket and minimum customer information |
| POST | `/api/v1/agent/tickets/{id}/messages` | SUPPORT_AGENT | Reply to an assigned ticket |
| PUT | `/api/v1/agent/tickets/{id}/status` | SUPPORT_AGENT | Update status on an assigned ticket using allowed transitions |
| GET | `/api/v1/admin/tickets` | ADMIN | All tickets |
| GET | `/api/v1/admin/tickets/{id}` | ADMIN | Any ticket |
| PUT | `/api/v1/admin/tickets/{id}` | ADMIN | Assign/reassign a support agent and/or perform an allowed status change |

### Admin dashboard and audit

| Method | Path | Roles | Notes |
|---|---|---|---|
| GET | `/api/v1/admin/audit` | ADMIN | Paginated audit log |

## Ownership enforcement rules

For every resource that belongs to a customer, the service layer must:

1. Load the resource by its server-assigned UUID.
2. Compare the resource's `owner_id` / `customer_id` with the principal's UUID.
3. Return `403 Forbidden` (not `404`) if the resource exists but is owned by a different customer.

**Exception:** `ADMIN` bypasses ownership checks. `SUPPORT_AGENT` has no ownership bypass; it accesses only ticket-related data through the agent endpoints.

## VULNERABLE mode deviation — IDOR (Scenario 2)

In `VULNERABLE` mode, the `VulnerableInvoiceService.getById(id)` method omits the ownership check, returning any invoice by UUID to any authenticated customer. The controller and DTO are unchanged; only the service implementation differs.

## Registration restriction

`POST /api/v1/auth/register` creates a user with the `CUSTOMER` role only. The role cannot be specified by the client. `SUPPORT_AGENT` and `ADMIN` accounts require instructor provisioning.
