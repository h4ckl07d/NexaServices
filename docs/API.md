# API contracts

All endpoints use the `/api/v1` prefix. Authenticated requests use the server-side session cookie. Mutating requests must include the CSRF token in `X-XSRF-TOKEN`.

Errors use the standard response shape:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Request parameters are invalid",
  "timestamp": "2026-12-19T12:00:00Z"
}
```

## Invoices

The secure invoice implementation uses parameterized repository queries and enforces customer ownership. `SUPPORT_AGENT` has no invoice access. `ADMIN` can access invoices only through the `/admin/invoices` routes.

### List customer invoices

`GET /api/v1/invoices`

Requires `CUSTOMER`. Returns only the authenticated customer's invoices.

| Query parameter | Type | Default | Constraints |
|---|---|---:|---|
| `page` | integer | `0` | `0` through `1000000` |
| `size` | integer | `20` | `1` through `100` |
| `status` | string | omitted | `DRAFT`, `ISSUED`, `PAID`, `OVERDUE` |

Invoices sort by `createdAt` descending. The response is a `PageResponse<InvoiceResponse>`:

```json
{
  "content": [
    {
      "id": "0b01ac8a-d1dd-4a28-b558-b82ac5672c4d",
      "reference": "INV-2026-0042",
      "description": "Synthetic service invoice",
      "amount": 125.40,
      "status": "ISSUED",
      "issuedAt": "2026-12-01",
      "dueAt": "2026-12-31",
      "createdAt": "2026-12-01T10:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

Monetary values are represented as JSON numbers backed by Java `BigDecimal` and stored in PostgreSQL `NUMERIC(12,2)`.

### Search customer invoices

`GET /api/v1/invoices/search?q={term}`

Requires `CUSTOMER`. Searches the caller's invoice reference and description case-insensitively. Supports the same `page`, `size`, and optional `status` parameters as the list endpoint. `q` is required, non-blank, and at most 100 characters. Search text is passed as a bound query parameter; SQL metacharacters are treated as ordinary search text. An empty result returns `200` with an empty `content` array.

### Get a customer invoice

`GET /api/v1/invoices/{id}`

Requires `CUSTOMER`. Returns the invoice if owned by the caller. A different customer's invoice returns `403`; an unknown UUID returns `404`.

### Admin invoice endpoints

| Method and path | Access and behavior |
|---|---|
| `GET /api/v1/admin/invoices` | `ADMIN`; paginated list across all customers, optionally filtered by `status` |
| `GET /api/v1/admin/invoices/search?q={term}` | `ADMIN`; paginated case-insensitive search across all customers, optionally filtered by `status` |
| `GET /api/v1/admin/invoices/{id}` | `ADMIN`; retrieve any existing invoice |

Customers and support agents receive `403` for admin invoice endpoints. Pagination and invoice status validation match the customer endpoints.

No invoice download endpoint is defined in the approved API design, so this module exposes invoice data only.

## Documents

Document binaries are stored outside the application web root under `APP_DOCUMENT_ROOT` (default `/app/documents`). The Docker Compose backend mounts the persistent `nexa_documents` named volume at that path. Database records store a server-generated identifier and never use the client filename as a storage path. Download and delete operations canonicalize and constrain resolved file paths beneath the configured root.

Uploaded files are limited to 5 MiB. The server accepts only PDF (`.pdf`, `application/pdf`), PNG (`.png`, `image/png`), JPEG (`.jpg`/`.jpeg`, `image/jpeg`), and DOCX (`.docx`, the OpenXML Word media type). Both the extension and declared content type must match a basic file signature/structure check. Upload endpoints require `multipart/form-data` and the standard CSRF header.

| Method and path | Access and behavior |
|---|---|
| `GET /api/v1/documents?page=0&size=20` | `CUSTOMER`; returns a paginated list of the caller's documents, newest first |
| `GET /api/v1/documents/{id}` | `CUSTOMER`; returns metadata for an owned document; another customer's document returns `403` |
| `GET /api/v1/documents/{id}/download` | `CUSTOMER`; downloads an owned file as an attachment and records a `DOCUMENT_DOWNLOAD` audit event |
| `POST /api/v1/admin/documents` | `ADMIN`; multipart fields `ownerId` (UUID), `file` (required), and optional `displayName`; creates the file and metadata, returning `201` |
| `GET /api/v1/admin/documents/{id}` | `ADMIN`; returns metadata for any existing document |
| `DELETE /api/v1/admin/documents/{id}` | `ADMIN`; removes the stored file and metadata, returning `204` |

Document metadata has this shape:

```json
{
  "id": "fd5e1c2b-2e9a-466d-8ae7-2f11fa048ddc",
  "displayName": "assessment.pdf",
  "mimeType": "application/pdf",
  "fileSize": 1234,
  "createdAt": "2026-12-01T10:00:00Z"
}
```

Customer pagination uses `page` from `0` through `1000000` and `size` from `1` through `100`. Customers and support agents receive `403` for admin upload, metadata, and delete endpoints. Invalid/missing uploads return `400`; unsupported file signatures/types return `400`; files over 5 MiB return `413`; missing document IDs return `404`.

## Support tickets

Ticket messages are returned in chronological order as part of ticket details. Message bodies are required, trimmed, and limited to 5000 characters. Ticket subjects are required and limited to 255 characters. Ticket statuses are `OPEN`, `IN_PROGRESS`, `RESOLVED`, and `CLOSED`.

Ticket detail responses contain `id`, `subject`, `status`, a minimal `customer` object (`id`, `firstName`, `lastName`, `email`), nullable `assignedAgent` (`id`, `firstName`, `lastName`), chronological `messages`, `createdAt`, and `updatedAt`. Each message contains `id`, `authorId`, `authorName`, `body`, and `createdAt`. Responses do not expose password hashes or other account fields.

| Method and path | Access and behavior |
|---|---|
| `POST /api/v1/tickets` | `CUSTOMER`; JSON `{"subject":"..."}` creates an `OPEN` ticket and returns `201` with its summary |
| `GET /api/v1/tickets?page=0&size=20` | `CUSTOMER`; paginated list of own tickets |
| `GET /api/v1/tickets/{id}` | `CUSTOMER`; own ticket details and message history; another customer's ticket returns `403` |
| `POST /api/v1/tickets/{id}/messages` | `CUSTOMER`; JSON `{"body":"..."}` appends a message to an owned, non-closed ticket and returns `201` |
| `GET /api/v1/agent/tickets?page=0&size=20` | `SUPPORT_AGENT`; paginated tickets assigned to the authenticated agent |
| `GET /api/v1/agent/tickets/{id}` | `SUPPORT_AGENT`; details and history for an assigned ticket, including only the customer's ID, name, and email |
| `POST /api/v1/agent/tickets/{id}/messages` | `SUPPORT_AGENT`; append a response to an assigned, non-closed ticket; returns `201` |
| `PUT /api/v1/agent/tickets/{id}/status` | `SUPPORT_AGENT`; JSON `{"status":"IN_PROGRESS"}` updates an assigned ticket through an allowed transition |
| `GET /api/v1/admin/tickets?page=0&size=20` | `ADMIN`; paginated list of all tickets |
| `GET /api/v1/admin/tickets/{id}` | `ADMIN`; details and history for any ticket |
| `PUT /api/v1/admin/tickets/{id}` | `ADMIN`; JSON may contain `agentId` (a SUPPORT_AGENT user UUID), `status`, or both; at least one is required |

Status transitions are `OPEN → IN_PROGRESS → RESOLVED`; a resolved ticket may be reopened to `IN_PROGRESS`. ADMINs may additionally close a resolved ticket. `CLOSED` is terminal, and closed tickets cannot receive messages. Agents can only access tickets assigned to them. Ticket creation, each posted message, assignment changes, and status changes create audit records. Pagination uses `page` from `0` through `1000000` and `size` from `1` through `100`.

## Administrator endpoints

All routes below require an authenticated `ADMIN` session. Authorization is enforced by the backend.

| Method and route | Contract |
|---|---|
| `GET /api/v1/admin/dashboard` | Aggregate counts of users, account states, roles, invoices by status, documents, and tickets by status |
| `GET /api/v1/admin/users?page=0&size=20` | Paginated user list, ordered by email |
| `GET /api/v1/admin/users/{id}` | User profile and account state |
| `PUT /api/v1/admin/users/{id}/status` | JSON `{"enabled": true}` activates an account; `false` deactivates it |
| `PUT /api/v1/admin/users/{id}/roles` | JSON `{"roles": ["CUSTOMER"]}` replaces the user's roles; accepted roles are `CUSTOMER`, `SUPPORT_AGENT`, and `ADMIN` |
| `GET /api/v1/admin/tickets?page=0&size=20` | Paginated list of all tickets |
| `GET /api/v1/admin/tickets/{id}` | Ticket detail and message history |
| `PUT /api/v1/admin/tickets/{id}` | Assign/reassign a SUPPORT_AGENT and/or perform an allowed status change |
| `GET /api/v1/admin/audit?page=0&size=20` | Paginated audit entries, newest first |

User and audit responses exclude password hashes, reset tokens, and session identifiers. Role updates must include at least one recognized role. An administrator cannot deactivate themselves, remove their own `ADMIN` role, or leave the system without an active administrator. Account-state and role changes are audited. Pagination uses `page` from `0` through `1000000` and `size` from `1` through `100`.
