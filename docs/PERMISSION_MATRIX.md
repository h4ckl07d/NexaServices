# Permission Matrix

Authorization is enforced by backend service/controller checks. Frontend route guards are UX only.

## Roles

| Role | Description | Provisioning |
|---|---|---|
| `CUSTOMER` | End-user account for invoices, documents, and tickets | Self-registration |
| `SUPPORT_AGENT` | Handles assigned support tickets | Seeded/provisioned lab account |
| `ADMIN` | Administrative access and oversight | Seeded/provisioned lab account |

## Endpoint permissions (summary)

### Public / authenticated

| Method | Path | Access | Notes |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | Creates CUSTOMER account |
| POST | `/api/v1/auth/login` | Public | Creates server-side session |
| POST | `/api/v1/auth/logout` | Authenticated | Invalidates session |
| POST | `/api/v1/auth/password-reset/request` | Public | Generic response |
| POST | `/api/v1/auth/password-reset/confirm` | Public | Token + new password |
| GET | `/api/v1/users/me` | Authenticated | Own profile |
| PUT | `/api/v1/users/me` | Authenticated | Own profile update |
| GET | `/api/v1/health` | Public | Health/CSRF bootstrap support |

### Customer

| Method | Path | Access | Notes |
|---|---|---|---|
| GET | `/api/v1/invoices` | CUSTOMER | Customer invoice list (paginated) |
| GET | `/api/v1/invoices/search` | CUSTOMER | Customer invoice search (paginated) |
| GET | `/api/v1/invoices/{id}` | CUSTOMER | Invoice detail by ID |
| GET | `/api/v1/documents` | CUSTOMER | Own document list |
| GET | `/api/v1/documents/{id}` | CUSTOMER | Own document metadata |
| GET | `/api/v1/documents/{reference}/download` | CUSTOMER | Document download by reference |
| GET | `/api/v1/documents/download?reference=...` | CUSTOMER | Query-parameter document download route |
| POST | `/api/v1/documents` | CUSTOMER | Upload own document |
| DELETE | `/api/v1/documents/{id}` | CUSTOMER | Delete own document |
| POST | `/api/v1/tickets` | CUSTOMER | Create ticket |
| GET | `/api/v1/tickets` | CUSTOMER | Own tickets |
| GET | `/api/v1/tickets/{id}` | CUSTOMER | Own ticket detail |
| POST | `/api/v1/tickets/{id}/messages` | CUSTOMER | Message on own ticket |

### Support agent

| Method | Path | Access | Notes |
|---|---|---|---|
| GET | `/api/v1/agent/tickets` | SUPPORT_AGENT | Assigned tickets |
| GET | `/api/v1/agent/tickets/{id}` | SUPPORT_AGENT | Assigned ticket detail |
| POST | `/api/v1/agent/tickets/{id}/messages` | SUPPORT_AGENT | Reply on assigned ticket |
| PUT | `/api/v1/agent/tickets/{id}/status` | SUPPORT_AGENT | Status update on assigned ticket |

### Admin

| Method | Path | Access | Notes |
|---|---|---|---|
| GET | `/api/v1/admin/dashboard` | ADMIN | Aggregate stats |
| GET | `/api/v1/admin/users` | ADMIN | User list |
| GET | `/api/v1/admin/users/{id}` | ADMIN | User detail |
| PUT | `/api/v1/admin/users/{id}/status` | ADMIN | Enable/disable user |
| PUT | `/api/v1/admin/users/{id}/roles` | ADMIN | Replace roles |
| GET | `/api/v1/admin/invoices` | ADMIN | All invoices |
| GET | `/api/v1/admin/invoices/search` | ADMIN | Search all invoices |
| GET | `/api/v1/admin/invoices/{id}` | ADMIN | Any invoice |
| POST | `/api/v1/admin/documents` | ADMIN | Upload document for owner |
| GET | `/api/v1/admin/documents/{id}` | ADMIN | Any document metadata |
| DELETE | `/api/v1/admin/documents/{id}` | ADMIN | Delete any document |
| GET | `/api/v1/admin/tickets` | ADMIN | All tickets |
| GET | `/api/v1/admin/tickets/{id}` | ADMIN | Any ticket |
| PUT | `/api/v1/admin/tickets/{id}` | ADMIN | Ticket admin update |
| GET | `/api/v1/admin/audit` | ADMIN | Audit log |

## Notes

- The backend is authoritative. Do not rely on UI hiding/disabled controls for security.
- This repository is a deliberately vulnerable training lab. Some endpoints intentionally contain training weaknesses; see [VULNERABILITY_SCENARIOS.md](VULNERABILITY_SCENARIOS.md) (instructor-only) for scenario mapping and evidence guidance.
- Do not expose raw reset tokens in API responses or logs.
