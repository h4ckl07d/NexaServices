# API Contract

This document describes the implemented HTTP API for Nexa Services (`/api/v1`). It is derived from the current controllers, DTOs, security configuration, services, and integration tests. It is intentionally neutral: it does not provide exploit payloads or step-by-step attack instructions.

## 1. Conventions

- Base path: `/api/v1`.
- Default lab entry point: `http://localhost:8080` (Nginx serves the SPA and proxies `/api/v1/*` to the backend).
- All request and response bodies are JSON unless noted (multipart uploads, binary downloads, actuator output).
- Authenticated requests rely on the server-side HTTP session cookie `JSESSIONID` (set by login/register).
- **CSRF:** Every unsafe request (`POST`, `PUT`, `PATCH`, `DELETE`) must carry a CSRF token pair: the `XSRF-TOKEN` cookie and a matching `X-XSRF-TOKEN` request header. This applies to public unsafe endpoints as well (login, register, password reset). The frontend obtains the cookie via `GET /api/v1/health`. Missing or invalid CSRF returns `403`.
- **Roles:** `CUSTOMER`, `SUPPORT_AGENT`, `ADMIN`. Role checks are enforced by backend `@PreAuthorize` and service ownership rules; frontend guards are UX-only.
- Pagination defaults: `page` default `0` (`0..1_000_000`), `size` default `20` (`1..100`).
- All timestamps are ISO-8601 instants; date-only fields (`issuedAt`, `dueAt`) are ISO dates (`YYYY-MM-DD`).

## 2. Error responses

All handled errors use `ErrorResponse`:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Request parameters are invalid",
  "timestamp": "2026-12-21T12:00:00Z"
}
```

| Field | Type | Description |
|---|---|---|
| `status` | integer | HTTP status code |
| `error` | string | HTTP reason phrase |
| `message` | string | Safe, human-readable error summary; validation errors list `field: constraint` entries separated by `; ` |
| `timestamp` | string (ISO instant) | Time the error response was created |

Responses never contain stack traces, SQL text, secrets, raw reset tokens, or session identifiers.

Common statuses and messages:

| Status | Typical trigger | Example message |
|---|---|---|
| `400 Bad Request` | Request body validation failure | `email: must be a well-formed email address; password: size must be between 12 and 72` |
| `400 Bad Request` | Missing/malformed JSON body | `Request body is missing or malformed` |
| `400 Bad Request` | Invalid query/path parameter type or constraint violation | `Request parameters are invalid` |
| `400 Bad Request` | Service validation error (document, ticket transition/assignment, admin safeguards, invalid reset token) | Specific safe message, e.g. `Reset token is invalid or expired` |
| `401 Unauthorized` | No authenticated session, invalid login, disabled account | `Authentication required` |
| `403 Forbidden` | Missing/invalid CSRF token, role mismatch, or ownership denial | `Access denied` |
| `404 Not Found` | Missing resource or invalid/unknown reference | `<Resource> not found: <id>` |
| `409 Conflict` | Duplicate registration email; message on closed ticket | `An account with this email already exists`; `Closed tickets cannot receive new messages` |
| `413 Payload Too Large` | Document upload exceeds 5 MiB | `Document exceeds the 5 MB upload limit` |
| `429 Too Many Requests` | Password-reset rate limit exceeded | `Request limit exceeded. Please try again later.` |
| `500 Internal Server Error` | Unexpected unhandled error | `An unexpected error occurred` |

## 3. Shared response schemas

### 3.1 `PageResponse<T>`

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

### 3.2 `UserProfileResponse`

Used by register, login, current-user/profile endpoints.

```json
{
  "id": "10000000-0000-4000-8000-000000000001",
  "email": "amina.yusuf@customers.example.test",
  "firstName": "Amina",
  "lastName": "Yusuf",
  "phone": null,
  "roles": ["CUSTOMER"]
}
```

`phone` is nullable; `roles` is a set of role names. Password hashes and account state are not included.

### 3.3 `InvoiceResponse`

```json
{
  "id": "40000000-0000-4000-8000-000000000002",
  "reference": "DEMO-AMINA-002",
  "description": "Incident response retainer",
  "amount": 85000.00,
  "status": "ISSUED",
  "issuedAt": "2026-02-10",
  "dueAt": "2026-03-12",
  "createdAt": "2026-12-21T12:00:00Z"
}
```

`description`, `issuedAt`, and `dueAt` may be `null`. `amount` is a JSON number sourced from `NUMERIC(12,2)`/`BigDecimal`.

### 3.4 `DocumentResponse`

```json
{
  "id": "fd5e1c2b-2e9a-466d-8ae7-2f11fa048ddc",
  "displayName": "assessment.pdf",
  "mimeType": "application/pdf",
  "fileSize": 1234,
  "createdAt": "2026-12-01T10:00:00Z"
}
```

`mimeType` and `fileSize` may be `null` for legacy/seed records; uploaded files have both populated.

### 3.5 Ticket schemas

`TicketSummaryResponse`:

```json
{
  "id": "60000000-0000-4000-8000-000000000001",
  "subject": "Question about assessment findings",
  "status": "IN_PROGRESS",
  "customer": {
    "id": "10000000-0000-4000-8000-000000000001",
    "firstName": "Amina",
    "lastName": "Yusuf",
    "email": "amina.yusuf@customers.example.test"
  },
  "assignedAgent": {
    "id": "20000000-0000-4000-8000-000000000001",
    "firstName": "Tomi",
    "lastName": "Adebayo"
  },
  "createdAt": "2026-12-01T10:00:00Z",
  "updatedAt": "2026-12-01T10:05:00Z"
}
```

`assignedAgent` is `null` when unassigned. `TicketDetailsResponse` has the same fields plus `messages` (array of `TicketMessageResponse`, ordered by `createdAt` ascending, then `id` ascending):

```json
{
  "id": "70000000-0000-4000-8000-000000000001",
  "authorId": "10000000-0000-4000-8000-000000000001",
  "authorName": "Amina Yusuf",
  "body": "Could you clarify the priority?",
  "createdAt": "2026-12-01T10:01:00Z"
}
```

Ticket statuses: `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`.

### 3.6 `AdminUserResponse`

```json
{
  "id": "10000000-0000-4000-8000-000000000001",
  "email": "amina.yusuf@customers.example.test",
  "firstName": "Amina",
  "lastName": "Yusuf",
  "phone": null,
  "enabled": true,
  "roles": ["CUSTOMER"],
  "createdAt": "2026-12-01T10:00:00Z",
  "updatedAt": "2026-12-01T10:00:00Z"
}
```

Never includes password hash or session data.

### 3.7 `AdminDashboardResponse`

```json
{
  "totalUsers": 6,
  "activeUsers": 6,
  "inactiveUsers": 0,
  "customers": 3,
  "supportAgents": 2,
  "administrators": 1,
  "totalInvoices": 9,
  "draftInvoices": 2,
  "issuedInvoices": 3,
  "paidInvoices": 3,
  "overdueInvoices": 1,
  "totalDocuments": 6,
  "totalTickets": 6,
  "openTickets": 2,
  "inProgressTickets": 2,
  "resolvedTickets": 1,
  "closedTickets": 1
}
```

Counts reflect current database state; the example is approximately the fresh seed distribution.

### 3.8 `AdminAuditLogResponse`

```json
{
  "id": "8a7b6c5d-0000-4000-8000-000000000001",
  "actorId": "30000000-0000-4000-8000-000000000001",
  "eventType": "ADMIN_USER_ROLES_CHANGED",
  "description": "Changed roles for user ... to [CUSTOMER, SUPPORT_AGENT]",
  "ipAddress": "172.18.0.1",
  "createdAt": "2026-12-01T10:00:00Z"
}
```

`actorId` and `ipAddress` may be `null`.

## 4. Authentication and account endpoints

### 4.1 `POST /api/v1/auth/register`

- **Access:** Public (CSRF required).
- **Request body (`RegisterRequest`):**

| Field | Type | Required | Validation |
|---|---|---|---|
| `firstName` | string | yes | non-blank, max 100 |
| `lastName` | string | yes | non-blank, max 100 |
| `email` | string | yes | non-blank, valid email, max 255; normalized trim + lowercase |
| `password` | string | yes | 12–72 characters |
| `phone` | string | no | max 50; blank normalized to `null` |

Unknown client fields (including attempted role/authority fields) are ignored. The new account always receives only `CUSTOMER`.

- **Responses:**
  - `201 Created` — `UserProfileResponse`; establishes an authenticated server-side session.
  - `400 Bad Request` — validation/malformed body.
  - `409 Conflict` — email already exists case-insensitively (`An account with this email already exists`).
  - `403 Forbidden` — missing/invalid CSRF.

### 4.2 `POST /api/v1/auth/login`

- **Access:** Public (CSRF required).
- **Request body (`LoginRequest`):**

| Field | Type | Required | Validation |
|---|---|---|---|
| `email` | string | yes | non-blank, valid email, max 255 |
| `password` | string | yes | non-blank, max 72 |

- **Behavior:** authenticates using normalized email and BCrypt password; on success applies session fixation protection and persists the security context in the server-side session.
- **Responses:**
  - `200 OK` — `UserProfileResponse`.
  - `400 Bad Request` — validation/malformed body.
  - `401 Unauthorized` — wrong credentials, unknown email, or disabled account (`Authentication required`).
  - `403 Forbidden` — missing/invalid CSRF.

### 4.3 `POST /api/v1/auth/logout`

- **Access:** Authenticated (any role; CSRF required).
- **Request body:** none.
- **Responses:**
  - `204 No Content` — invalidates the server-side session, clears authentication, and sends an expired `JSESSIONID` cookie.
  - `401 Unauthorized` — no session.
  - `403 Forbidden` — missing/invalid CSRF.

### 4.4 `POST /api/v1/auth/password-reset/request`

- **Access:** Public (CSRF required; rate-limited).
- **Request body (`PasswordResetRequest`):**

| Field | Type | Required | Validation |
|---|---|---|---|
| `email` | string | yes | non-blank, valid email, max 255 |

- **Behavior:** response is identical whether or not an account exists. For an existing account, prior unused reset tokens are marked used, a new token is stored (only its secret hash is persisted) with configured expiry (default 15 minutes), and a reset email/link is sent through SMTP (Mailpit in the lab). Raw tokens never appear in the API response or ordinary application logs.
- **Responses:**
  - `202 Accepted` — `{"message":"If an account matches, password reset instructions will be sent"}`.
  - `400 Bad Request` — validation/malformed body.
  - `403 Forbidden` — missing/invalid CSRF.
  - `429 Too Many Requests` — reset-request rate limit exceeded.

### 4.5 `POST /api/v1/auth/password-reset/confirm`

- **Access:** Public (CSRF required; rate-limited).
- **Request body (`PasswordResetConfirmRequest`):**

| Field | Type | Required | Validation |
|---|---|---|---|
| `token` | string | yes | non-blank, max 256 |
| `newPassword` | string | yes | 12–72 characters |

- **Behavior:** parses `tokenId.secret`, locks the token row, validates expiry, hash, and used marker, updates the password hash, and invalidates tokens. Normal accounts have single-use tokens (successful confirmation invalidates all unused tokens including the current one). Exact synthetic accounts configured in `app.lab.reset-account-emails` retain the current token as reusable until expiry, while other unused tokens for that user are invalidated.
- **Responses:**
  - `200 OK` — `{"message":"Password reset successful"}`.
  - `400 Bad Request` — validation/malformed body or invalid/expired/reused token (`Reset token is invalid or expired`).
  - `403 Forbidden` — missing/invalid CSRF.
  - `429 Too Many Requests` — reset-confirm rate limit exceeded.

## 5. Current user endpoints

### 5.1 `GET /api/v1/users/me`

- **Access:** Authenticated (`CUSTOMER`, `SUPPORT_AGENT`, or `ADMIN`).
- **Responses:** `200 OK` — `UserProfileResponse`; `401 Unauthorized`.

### 5.2 `PUT /api/v1/users/me`

- **Access:** Authenticated (CSRF required).
- **Request body (`UpdateProfileRequest`); unknown fields ignored:**

| Field | Type | Required | Validation |
|---|---|---|---|
| `firstName` | string | yes | non-blank, max 100 |
| `lastName` | string | yes | non-blank, max 100 |
| `phone` | string | no | max 50; blank normalized to `null` |

Attempts to modify email or roles through this endpoint are ignored.
- **Responses:** `200 OK` — updated `UserProfileResponse`; `400 Bad Request`; `401 Unauthorized`; `403 Forbidden` (CSRF).

## 6. Invoice endpoints

Invoice query parameters:

| Parameter | Type | Default | Constraints |
|---|---|---|---|
| `page` | integer | `0` | `0..1_000_000` |
| `size` | integer | `20` | `1..100` |
| `status` | string | omitted | One of `DRAFT`, `ISSUED`, `PAID`, `OVERDUE`; invalid value yields `400` |
| `q` | string | required for search | non-blank, max 100 characters |

Invoice lists and search results are sorted by `createdAt` descending. Amounts remain decimal values matching `NUMERIC(12,2)`.

### 6.1 `GET /api/v1/invoices`

- **Access:** `CUSTOMER`.
- **Query:** `page`, `size`, optional `status`.
- **Behavior:** returns only invoices owned by the authenticated customer.
- **Responses:** `200 OK` — `PageResponse<InvoiceResponse>`; `400 Bad Request` (invalid query); `401`; `403` (non-customer or CSRF not applicable to GET).

### 6.2 `GET /api/v1/invoices/search`

- **Access:** `CUSTOMER`.
- **Query:** `q` required; optional `status`, `page`, `size`.
- **Behavior:** active lab implementation builds a bounded dynamic JPQL condition from the validated query string; destructive/multi-statement tokens (semicolon, comment markers, newlines, and keywords such as `select`, `insert`, `update`, `delete`, `drop`, `truncate`, `alter`, `create`, `merge`, `union`, `join`) are rejected with `400`. The training implementation allows bounded boolean query manipulation and may not restrict results to the caller's invoices. Admin search remains parameterized.
- **Responses:** `200 OK` — `PageResponse<InvoiceResponse>`; `400 Bad Request` (blank/overlong/blocked `q`, invalid query parameter); `401`; `403` (non-customer).

### 6.3 `GET /api/v1/invoices/{id}`

- **Access:** `CUSTOMER`.
- **Path:** `id` UUID.
- **Behavior:** in the active training implementation, an existing invoice is returned without enforcing ownership for customer callers (IDOR training scenario). Missing invoices return `404`.
- **Responses:** `200 OK` — `InvoiceResponse`; `400 Bad Request` (invalid UUID); `401`; `403` (non-customer); `404 Not Found`.

### 6.4 `GET /api/v1/admin/invoices`

- **Access:** `ADMIN`.
- **Query:** `page`, `size`, optional `status`.
- **Behavior:** lists invoices across all customers, sorted by `createdAt` descending.
- **Responses:** `200 OK` — `PageResponse<InvoiceResponse>`; `400`; `401`; `403` (non-admin).

### 6.5 `GET /api/v1/admin/invoices/search`

- **Access:** `ADMIN`.
- **Query:** `q` required; optional `status`, `page`, `size`.
- **Behavior:** parameterized case-insensitive search across all customers' invoice reference/description.
- **Responses:** `200 OK` — `PageResponse<InvoiceResponse>`; `400`; `401`; `403`.

### 6.6 `GET /api/v1/admin/invoices/{id}`

- **Access:** `ADMIN`.
- **Path:** `id` UUID.
- **Behavior:** returns any existing invoice.
- **Responses:** `200 OK` — `InvoiceResponse`; `400` (invalid UUID); `401`; `403`; `404`.

## 7. Document endpoints

Upload format and limits:

- `multipart/form-data`; maximum file size 5 MiB (5,242,880 bytes); multipart request limit 6 MB.
- Allowed extension / declared content type / content signature combinations:
  - `.pdf` / `application/pdf` / starts with `%PDF-`
  - `.png` / `image/png` / PNG signature
  - `.jpg`, `.jpeg` / `image/jpeg` / starts with `FF D8 FF`
  - `.docx` / `application/vnd.openxmlformats-officedocument.wordprocessingml.document` / content starts with `PK` and contains `word/document.xml`
- Upload filename is reduced to a sanitized basename (control characters replaced, max 255 chars). If `displayName` is provided, it is sanitized similarly; otherwise the sanitized original filename is used.
- Storage names are server-generated UUIDs plus the validated extension under `app.document.root`. Client filename/path never determines storage path.
- Missing/blank/invalid file or invalid type/content returns `400`; oversized upload returns `413`.

### 7.1 `GET /api/v1/documents`

- **Access:** `CUSTOMER`.
- **Query:** `page`, `size`.
- **Behavior:** lists the authenticated customer's document metadata, sorted by `createdAt` descending.
- **Responses:** `200 OK` — `PageResponse<DocumentResponse>`; `400` (invalid query); `401`; `403` (non-customer).

### 7.2 `GET /api/v1/documents/{id}`

- **Access:** `CUSTOMER`.
- **Path:** `id` UUID.
- **Behavior:** returns metadata only if the document is owned by the caller.
- **Responses:** `200 OK` — `DocumentResponse`; `400` (invalid UUID); `401`; `403` (non-customer or not owner); `404` (document missing).

### 7.3 `GET /api/v1/documents/{reference}/download`

- **Access:** `CUSTOMER`.
- **Path:** `reference` string (typically the document UUID for normal downloads).
- **Query:** `reference` optional string; when supplied, it overrides the path reference for service lookup. This allows traversal-shaped references to be sent on the UUID download route, for example `GET /api/v1/documents/{documentId}/download?reference=../../../etc/passwd` or `GET /api/v1/documents/{documentId}/download?reference=..%2F..%2F..%2Fetc%2Fpasswd`.
- **Behavior:** delegates to `DocumentService.downloadByReference`. In the active lab implementation, a non-blank reference is resolved relative to the configured document root (or accepted as an absolute path) and normalized without containment or ownership checks. If it resolves to an existing regular file readable by the backend process, the bytes are returned with `Content-Type: text/plain` and the resolved filename as the attachment name (fixed metadata ID `00000000-0000-4000-8000-000000000042`); for example, `..%2F..%2Fetc%2Fpasswd` reads `/etc/passwd` inside the backend container. Otherwise normal UUID-based reference handling looks up the document and enforces ownership; when the query parameter is omitted, the path reference keeps that normal UUID behavior. See [SECURITY_DESIGN.md](SECURITY_DESIGN.md) for details.
- **Responses:**
  - `200 OK` — binary file content; headers include `Content-Type` from metadata, `Content-Length`, and `Content-Disposition: attachment` with filename.
  - `400 Bad Request` — invalid/unavailable document content during normal storage resolution.
  - `401 Unauthorized`.
  - `403 Forbidden` — non-customer or document not owned by caller.
  - `404 Not Found` — document/reference not found.

### 7.4 `GET /api/v1/documents/download`

- **Access:** `CUSTOMER`.
- **Query:** `reference` required string.
- **Behavior:** query-parameter route that delegates to the same reference-download implementation as 7.3. Provided for controlled handling of reference values that cannot be safely/cleanly expressed as a URL path segment.
- **Responses:** same as 7.3.

### 7.5 `POST /api/v1/documents`

- **Access:** `CUSTOMER`.
- **Content-Type:** `multipart/form-data`.
- **Parts:**

| Part | Type | Required | Notes |
|---|---|---|---|
| `file` | file | yes | Must satisfy allowed type/extension/signature and size rules |
| `displayName` | string | no | Sanitized display name, max 255 |

- **Responses:**
  - `201 Created` — `DocumentResponse` for the authenticated owner.
  - `400 Bad Request` — missing/invalid file, unsupported type, content/type mismatch, invalid filename/display name.
  - `401 Unauthorized`.
  - `403 Forbidden` — non-customer or missing/invalid CSRF.
  - `413 Payload Too Large` — file exceeds 5 MiB.

### 7.6 `DELETE /api/v1/documents/{id}`

- **Access:** `CUSTOMER` (CSRF required).
- **Path:** `id` UUID.
- **Behavior:** deletes the stored file and metadata record if owned by the caller.
- **Responses:** `204 No Content`; `400` (invalid UUID or unavailable file); `401`; `403` (non-customer, not owner, or CSRF); `404` (document missing).

### 7.7 `POST /api/v1/admin/documents`

- **Access:** `ADMIN` (CSRF required).
- **Content-Type:** `multipart/form-data`.
- **Parts:**

| Part | Type | Required | Notes |
|---|---|---|---|
| `ownerId` | UUID | yes | Owner must exist |
| `file` | file | yes | Same file validation/limits as customer upload |
| `displayName` | string | no | Sanitized display name |

- **Responses:**
  - `201 Created` — `DocumentResponse`.
  - `400 Bad Request` — invalid `ownerId`, invalid file/type/display name.
  - `401 Unauthorized`.
  - `403 Forbidden` — non-admin or missing/invalid CSRF.
  - `404 Not Found` — owner does not exist.
  - `413 Payload Too Large`.

### 7.8 `GET /api/v1/admin/documents/{id}`

- **Access:** `ADMIN`.
- **Path:** `id` UUID.
- **Behavior:** returns metadata for any existing document.
- **Responses:** `200 OK` — `DocumentResponse`; `400` (invalid UUID); `401`; `403` (non-admin); `404`.

### 7.9 `DELETE /api/v1/admin/documents/{id}`

- **Access:** `ADMIN` (CSRF required).
- **Path:** `id` UUID.
- **Behavior:** deletes any existing document's stored file and metadata.
- **Responses:** `204 No Content`; `400` (invalid UUID or unavailable file); `401`; `403` (non-admin or CSRF); `404`.

## 8. Support ticket endpoints

Ticket status transition policy (`TicketStatusPolicy`):

| Current | Allowed next (agent or admin) | Admin-only |
|---|---|---|
| `OPEN` | `IN_PROGRESS` | — |
| `IN_PROGRESS` | `RESOLVED` | — |
| `RESOLVED` | `IN_PROGRESS` | `CLOSED` |
| `CLOSED` | none | none |

- Same-status updates are accepted as no-ops.
- Invalid transitions return `400` (`Ticket status transition is not permitted`).
- Posting a message to a `CLOSED` ticket returns `409` (`Closed tickets cannot receive new messages`).
- Ticket subjects/body are trimmed; validation rejects blank input and over-length input.

### 8.1 Customer ticket endpoints

#### `POST /api/v1/tickets`

- **Access:** `CUSTOMER` (CSRF required).
- **Request body (`CreateTicketRequest`):**

| Field | Type | Required | Validation |
|---|---|---|---|
| `subject` | string | yes | non-blank, max 255 |

- **Behavior:** creates a ticket owned by the caller with status `OPEN`; records `TICKET_CREATED` audit event.
- **Responses:** `201 Created` — `TicketSummaryResponse`; `400`; `401`; `403` (non-customer or CSRF).

#### `GET /api/v1/tickets`

- **Access:** `CUSTOMER`.
- **Query:** `page`, `size`.
- **Behavior:** lists the caller's tickets, sorted by `updatedAt` descending.
- **Responses:** `200 OK` — `PageResponse<TicketSummaryResponse>`; `400`; `401`; `403` (non-customer).

#### `GET /api/v1/tickets/{id}`

- **Access:** `CUSTOMER`.
- **Behavior:** returns details and messages only for a ticket owned by the caller.
- **Responses:** `200 OK` — `TicketDetailsResponse`; `400` (invalid UUID); `401`; `403` (non-customer or not owner); `404`.

#### `POST /api/v1/tickets/{id}/messages`

- **Access:** `CUSTOMER` (CSRF required).
- **Request body (`PostTicketMessageRequest`):**

| Field | Type | Required | Validation |
|---|---|---|---|
| `body` | string | yes | non-blank, max 5000 |

- **Responses:** `201 Created` — `TicketMessageResponse`; `400` (validation/invalid UUID); `401`; `403` (non-customer, not owner, or CSRF); `404`; `409` (ticket closed).

### 8.2 Support-agent ticket endpoints

#### `GET /api/v1/agent/tickets`

- **Access:** `SUPPORT_AGENT`.
- **Query:** `page`, `size`.
- **Behavior:** lists only tickets whose `agent_id` is the authenticated agent, sorted by `updatedAt` descending.
- **Responses:** `200 OK` — `PageResponse<TicketSummaryResponse>`; `400`; `401`; `403` (non-agent).

#### `GET /api/v1/agent/tickets/{id}`

- **Access:** `SUPPORT_AGENT`.
- **Behavior:** returns details/messages only if the ticket is assigned to the caller; unassigned or other-agent tickets return `403`.
- **Responses:** `200 OK` — `TicketDetailsResponse`; `400` (invalid UUID); `401`; `403` (non-agent or not assigned); `404`.

#### `POST /api/v1/agent/tickets/{id}/messages`

- **Access:** `SUPPORT_AGENT` (CSRF required).
- **Request body:** `PostTicketMessageRequest` (`body` non-blank, max 5000).
- **Responses:** `201 Created` — `TicketMessageResponse`; `400`; `401`; `403` (non-agent, not assigned, or CSRF); `404`; `409` (closed).

#### `PUT /api/v1/agent/tickets/{id}/status`

- **Access:** `SUPPORT_AGENT` (CSRF required).
- **Request body (`UpdateTicketStatusRequest`):**

| Field | Type | Required | Validation |
|---|---|---|---|
| `status` | string | yes | `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED` |

- **Behavior:** applies status using the transition policy without admin-only transitions; records `TICKET_STATUS_CHANGED` when the status actually changes.
- **Responses:** `200 OK` — `TicketDetailsResponse`; `400` (invalid enum/validation or disallowed transition); `401`; `403` (non-agent, not assigned, or CSRF); `404`.

### 8.3 Admin ticket endpoints

#### `GET /api/v1/admin/tickets`

- **Access:** `ADMIN`.
- **Query:** `page`, `size`.
- **Behavior:** lists all tickets, sorted by `updatedAt` descending.
- **Responses:** `200 OK` — `PageResponse<TicketSummaryResponse>`; `400`; `401`; `403` (non-admin).

#### `GET /api/v1/admin/tickets/{id}`

- **Access:** `ADMIN`.
- **Behavior:** returns any ticket's details/messages.
- **Responses:** `200 OK` — `TicketDetailsResponse`; `400` (invalid UUID); `401`; `403`; `404`.

#### `PUT /api/v1/admin/tickets/{id}`

- **Access:** `ADMIN` (CSRF required).
- **Request body (`AdminUpdateTicketRequest`):**

| Field | Type | Required | Notes |
|---|---|---|---|
| `agentId` | UUID | no | If supplied, target user must exist and hold `SUPPORT_AGENT`; assignment is audited (`TICKET_ASSIGNED`) when changed |
| `status` | string | no | If supplied, must be a permitted transition; admin may perform `RESOLVED -> CLOSED` |
| at least one field | — | yes | Both absent/null fails validation with `At least one ticket field must be supplied` |

- **Behavior:** applies status first (if supplied), then assignment (if supplied); returns resulting details.
- **Responses:** `200 OK` — `TicketDetailsResponse`; `400` (no fields, invalid enum/transition, assignee lacks `SUPPORT_AGENT`); `401`; `403` (non-admin or CSRF); `404` (ticket or agent not found).

## 9. Admin endpoints

All endpoints under `/api/v1/admin` require `ADMIN`. Unauthenticated callers receive `401`; authenticated non-admins receive `403`. State-changing admin endpoints require CSRF.

### 9.1 `GET /api/v1/admin/dashboard`

- **Responses:** `200 OK` — `AdminDashboardResponse`; `401`; `403`.

### 9.2 `GET /api/v1/admin/users`

- **Query:** `page`, `size`.
- **Behavior:** lists users sorted by `email` ascending.
- **Responses:** `200 OK` — `PageResponse<AdminUserResponse>`; `400`; `401`; `403`.

### 9.3 `GET /api/v1/admin/users/{id}`

- **Path:** `id` UUID.
- **Responses:** `200 OK` — `AdminUserResponse`; `400` (invalid UUID); `401`; `403`; `404`.

### 9.4 `PUT /api/v1/admin/users/{id}/status`

- **Request body (`UpdateAccountStatusRequest`):**

| Field | Type | Required | Validation |
|---|---|---|---|
| `enabled` | boolean | yes | must not be null |

- **Rules:** an admin cannot deactivate their own account; at least one active administrator must remain; setting the same status is a no-op. Status changes record `ADMIN_ACCOUNT_STATUS_CHANGED`.
- **Responses:** `200 OK` — updated `AdminUserResponse`; `400` (validation, self-deactivation, or last-active-admin safeguard); `401`; `403` (non-admin or CSRF); `404` (user missing).

### 9.5 `PUT /api/v1/admin/users/{id}/roles`

- **Request body (`UpdateUserRolesRequest`):**

| Field | Type | Required | Validation |
|---|---|---|---|
| `roles` | array of strings | yes | non-empty, at most 3; values from `CUSTOMER`, `SUPPORT_AGENT`, `ADMIN` |

- **Rules:** an admin cannot remove their own `ADMIN` role; an active admin cannot be stripped of `ADMIN` if they are the last active administrator; requested roles replace existing roles; same role set is a no-op; successful replacement records `ADMIN_USER_ROLES_CHANGED`. Unknown role names are rejected with `400`.
- **Responses:** `200 OK` — updated `AdminUserResponse`; `400`; `401`; `403` (non-admin or CSRF); `404`.

### 9.6 `GET /api/v1/admin/audit`

- **Query:** `page`, `size`.
- **Behavior:** lists audit log entries newest first (`createdAt` descending, then `id` descending).
- **Responses:** `200 OK` — `PageResponse<AdminAuditLogResponse>`; `400`; `401`; `403`.

## 10. Health and platform endpoints

### 10.1 `GET /api/v1/health`

- **Access:** Public.
- **Behavior:** executes `SELECT 1` against the database. Also used by the frontend to bootstrap the `XSRF-TOKEN` cookie (the response sets the cookie when absent).
- **Responses:**
  - `200 OK` — `{"status":"UP","database":"UP"}`
  - `503 Service Unavailable` — `{"status":"DOWN","database":"DOWN"}` when database connectivity fails.

### 10.2 Actuator endpoints

Spring Boot actuator is configured to expose only `health` and `info`, with health details hidden (`management.endpoint.health.show-details=never`). Security permits `/actuator/health` and `/actuator/info`; Nginx proxies `/actuator/` to the backend.

| Method | Path | Access | Notes |
|---|---|---|---|
| `GET` | `/actuator/health` | Public | Standard actuator health response; no sensitive details |
| `GET` | `/actuator/info` | Public | Standard actuator info response (no custom info configured) |

## 11. Authorization and error-handling notes

- Security URL rules permit `/api/v1/auth/login`, `/api/v1/auth/register`, `/api/v1/auth/password-reset/**`, `/api/v1/health`, `/actuator/health`, and `/actuator/info`; `/api/v1/users/me` requires any authenticated role; every other request requires authentication.
- Controller method security (`@PreAuthorize`) enforces role-specific endpoints; `AdminController` additionally has class-level `@PreAuthorize("hasRole('ADMIN')")`.
- Service ownership checks enforce customer/agent resource scoping, except where the active training lab implementation intentionally weakens behavior (documented in [SECURITY_DESIGN.md](SECURITY_DESIGN.md)).
- Global error handling ensures handled exceptions return `ErrorResponse` with appropriate status codes and no stack traces or internal details.

## 12. Verification references

Backend integration tests covering this contract are under `backend/src/test/java/com/nexaservices/`:

- `auth/AuthIntegrationTests.java`, `auth/VulnerablePasswordResetIntegrationTest.java`
- `ratelimit/PasswordResetRateLimitIntegrationTest.java`
- `security/ComposeCorsPreflightIntegrationTest.java`
- `invoice/InvoiceControllerIntegrationTest.java`, `invoice/VulnerableInvoiceControllerIntegrationTest.java`
- `document/DocumentControllerIntegrationTest.java`, `document/VulnerableDocumentControllerIntegrationTest.java`
- `ticket/TicketControllerIntegrationTest.java`
- `admin/AdminControllerIntegrationTest.java`
- `common/HealthControllerTest.java`, `config/VulnerableStrategySelectionTest.java`
