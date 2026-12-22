# API Contract

All endpoints are under `/api/v1`. Authenticated requests use the server-side session cookie. Mutating requests (`POST`, `PUT`, `DELETE`) must include the CSRF token in the `X-XSRF-TOKEN` header.

This document describes the current API contract for the Nexa Services training lab. It is intentionally neutral: it does not include exploit payloads or step-by-step attack guidance.

## Error shape

Errors return a consistent JSON object:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Request parameters are invalid",
  "timestamp": "2026-12-21T12:00:00Z"
}
```

Validation errors may include a `fieldErrors` object. Responses must not contain stack traces, SQL, secrets, raw password-reset tokens, or session identifiers.

## Authentication

| Method | Path | Auth | Notes |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | Registers a CUSTOMER account. Client-supplied role/email authority fields are not trusted for privilege escalation. |
| POST | `/api/v1/auth/login` | Public | Authenticates user and creates a server-side session. |
| POST | `/api/v1/auth/logout` | Authenticated | Invalidates the current session. |
| POST | `/api/v1/auth/password-reset/request` | Public | Accepts reset request for an email address. Response is generic and does not reveal account existence. |
| POST | `/api/v1/auth/password-reset/confirm` | Public | Confirms password reset with a token and new password. |

## Current user

| Method | Path | Auth | Notes |
|---|---|---|---|
| GET | `/api/v1/users/me` | Authenticated | Returns the current user's profile. |
| PUT | `/api/v1/users/me` | Authenticated | Updates allowed profile fields for the current user. |

## Invoices

| Method | Path | Auth | Notes |
|---|---|---|---|
| GET | `/api/v1/invoices` | CUSTOMER | Paginated list of invoices for the authenticated customer. Supports `page`, `size`, and optional `status`. |
| GET | `/api/v1/invoices/search` | CUSTOMER | Paginated search for the authenticated customer's invoices. Requires `q`; supports `page`, `size`, and optional `status`. |
| GET | `/api/v1/invoices/{id}` | CUSTOMER | Returns invoice detail by UUID. |
| GET | `/api/v1/admin/invoices` | ADMIN | Paginated list of invoices across customers; supports optional `status`. |
| GET | `/api/v1/admin/invoices/search` | ADMIN | Paginated search across customers; requires `q`; supports optional `status`. |
| GET | `/api/v1/admin/invoices/{id}` | ADMIN | Returns any existing invoice by UUID. |

Common query parameters:

| Parameter | Type | Default | Constraints |
|---|---|---:|---|
| `page` | integer | `0` | >= 0 |
| `size` | integer | `20` | 1-100 |
| `status` | string | omitted | `DRAFT`, `ISSUED`, `PAID`, `OVERDUE` |
| `q` | string | required for search | non-blank, max 100 chars |

## Documents

Document uploads use `multipart/form-data` and are limited to 5 MiB. Allowed types are PDF, PNG, JPEG, and DOCX (extension/content type/signature checks apply). Document storage paths are server-generated under the configured document root.

| Method | Path | Auth | Notes |
|---|---|---|---|
| GET | `/api/v1/documents` | CUSTOMER | Paginated list of the authenticated customer's documents (`page`, `size`). |
| GET | `/api/v1/documents/{id}` | CUSTOMER | Returns metadata for a document owned by the authenticated customer. |
| GET | `/api/v1/documents/{reference}/download` | CUSTOMER | Downloads a document by reference value. Returns file content as an attachment. |
| GET | `/api/v1/documents/download?reference={value}` | CUSTOMER | Query-parameter download route. Provided for controlled lab handling of reference values that cannot be safely expressed as a URL path segment. |
| POST | `/api/v1/documents` | CUSTOMER | Uploads a document for the authenticated customer. Multipart fields: `file` (required), optional `displayName`. |
| DELETE | `/api/v1/documents/{id}` | CUSTOMER | Deletes a customer-owned document. |
| POST | `/api/v1/admin/documents` | ADMIN | Uploads a document for a specified owner. Multipart fields: `ownerId` (UUID), `file` (required), optional `displayName`. |
| GET | `/api/v1/admin/documents/{id}` | ADMIN | Returns metadata for any existing document. |
| DELETE | `/api/v1/admin/documents/{id}` | ADMIN | Deletes any existing document and its stored file. |

Document metadata shape:

```json
{
  "id": "fd5e1c2b-2e9a-466d-8ae7-2f11fa048ddc",
  "displayName": "assessment.pdf",
  "mimeType": "application/pdf",
  "fileSize": 1234,
  "createdAt": "2026-12-01T10:00:00Z"
}
```

## Support tickets

Ticket statuses are `OPEN`, `IN_PROGRESS`, `RESOLVED`, and `CLOSED`. Message bodies and subjects are validated and trimmed.

| Method | Path | Auth | Notes |
|---|---|---|---|
| POST | `/api/v1/tickets` | CUSTOMER | Creates a ticket. |
| GET | `/api/v1/tickets` | CUSTOMER | Paginated list of the authenticated customer's tickets. |
| GET | `/api/v1/tickets/{id}` | CUSTOMER | Returns ticket detail/messages for an owned ticket. |
| POST | `/api/v1/tickets/{id}/messages` | CUSTOMER | Adds a message to an owned ticket. |
| GET | `/api/v1/agent/tickets` | SUPPORT_AGENT | Paginated list of tickets assigned to the authenticated agent. |
| GET | `/api/v1/agent/tickets/{id}` | SUPPORT_AGENT | Returns assigned ticket details/messages. |
| POST | `/api/v1/agent/tickets/{id}/messages` | SUPPORT_AGENT | Adds a message to an assigned ticket. |
| PUT | `/api/v1/agent/tickets/{id}/status` | SUPPORT_AGENT | Updates status for an assigned ticket using allowed transitions. |
| GET | `/api/v1/admin/tickets` | ADMIN | Paginated list of all tickets. |
| GET | `/api/v1/admin/tickets/{id}` | ADMIN | Returns any ticket detail/messages. |
| PUT | `/api/v1/admin/tickets/{id}` | ADMIN | Admin ticket update (assignment/status as supported by the API contract). |

## Admin

| Method | Path | Auth | Notes |
|---|---|---|---|
| GET | `/api/v1/admin/dashboard` | ADMIN | Aggregate dashboard statistics. |
| GET | `/api/v1/admin/users` | ADMIN | Paginated user list. |
| GET | `/api/v1/admin/users/{id}` | ADMIN | User detail/profile/account state. |
| PUT | `/api/v1/admin/users/{id}/status` | ADMIN | Enables/disables a user account. |
| PUT | `/api/v1/admin/users/{id}/roles` | ADMIN | Replaces user roles. |
| GET | `/api/v1/admin/audit` | ADMIN | Paginated audit log (newest first). |

## Health

| Method | Path | Auth | Notes |
|---|---|---|---|
| GET | `/api/v1/health` | Public | Basic health endpoint; also used by the frontend CSRF bootstrap flow. |
