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
