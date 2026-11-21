# API Documentation

Base URL: `http://localhost:8080`

Interactive docs: `http://localhost:8080/swagger-ui.html` (OpenAPI JSON at `/v3/api-docs`). Click **Authorize** and paste the JWT to call protected endpoints.

Authentication: Bearer JWT (`Authorization: Bearer <token>`), except for public endpoints listed below.

Request/response format: `application/json`

---

## Authentication

### Roles

| Role | Description |
| --- | --- |
| `USER` | Default role for registered customers. Can manage their own profile and their own addresses, and read the catalog |
| `ADMIN` | Full access to customers, categories, products, and addresses |

Tokens expire after 60 minutes by default (`JWT_EXPIRATION_MINUTES`). Send the token on every protected request:

```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

### Public endpoints

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/product`, `GET /api/product/{id}`
- `GET /api/product-variants`, `GET /api/product-variants/{id}`
- `GET /api/category`, `GET /api/category/{id}`

Everything else requires a token.

### POST /api/auth/register

Register a customer and log them in. The account is always created with role `USER`. Returns `201 Created` with the customer and a JWT, so the client can store the token and call protected endpoints without a separate `POST /api/auth/login`.

Request body is the same as `POST /api/customer`:

```json
{
  "userName": "Reth Chhaiya",
  "email": "reth@example.com",
  "phone": "012345678",
  "password": "mysecret123"
}
```

Response:

```json
{
  "customerResponse": {
    "id": 1,
    "userName": "Reth Chhaiya",
    "email": "reth@example.com",
    "phone": "012345678",
    "createdAt": "2026-11-16T17:50:18.974963",
    "role": "USER"
  },
  "tokenResponse": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 3600
  }
}
```

Errors: `409` with message `Email already exist`.

### POST /api/auth/login

Returns `200 OK` with a JWT.

```json
{
  "email": "reth@example.com",
  "password": "mysecret123"
}
```

Response:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600
}
```

Error: `401` with message `Invalid email or password`.

### Authorization matrix

| Endpoint | Public | USER | ADMIN |
| --- | --- | --- | --- |
| POST `/api/auth/register`, `/api/auth/login` | yes | — | — |
| GET `/api/product*`, `/api/category*`, `/api/product-variants*` | yes | yes | yes |
| POST/PUT/DELETE product, category | no | no | yes |
| POST `/api/product-variants` | no | no | yes |
| PUT/DELETE `/api/product-variants/{id}` | no | yes | yes |
| GET `/api/customer` (list) | no | no | yes |
| POST `/api/customer` | no | no | yes |
| GET/PUT `/api/customer/me` | no | self | self |
| GET/PUT `/api/customer/{id}` | no | self only | any |
| DELETE `/api/customer/{id}` | no | no | yes |
| PUT `/api/customer/{id}/role` | no | no | yes |
| POST `/api/address` | no | own `customerId` only | any customer |
| GET `/api/address` | no | own addresses only | all or filtered |
| GET/PUT/DELETE `/api/address/{id}` | no | owner only | any |

Requests for another customer's profile or address return `404` to avoid revealing that the resource exists. Missing or invalid tokens return `401`; insufficient roles return `403`.

An initial admin can be bootstrapped with the `ADMIN_EMAIL` and `ADMIN_PASSWORD` environment variables, or by promoting an existing customer:

```sql
UPDATE customers SET role = 'ADMIN' WHERE email = 'admin@example.com';
```

---

## Error format

All business errors use this shape:

```json
{
  "status": 404,
  "error": "Not found",
  "message": "Category not found with id: 999"
}
```

| HTTP status | error value | Meaning |
| --- | --- | --- |
| 400 | Bad request | Invalid parent category, invalid sort field, invalid sort direction, or password longer than 72 bytes |
| 401 | Unauthorized | Missing or invalid token, or invalid login credentials |
| 403 | Forbidden | The token's role or ownership does not allow the operation |
| 404 | Not found | Customer, category, product, product variant, address, parent category, or a variant's product not found; also returned when a USER requests another customer's profile or address |
| 409 | Duplicate | Email, slug, product name, or SKU already used |
| 409 | Conflict | Category cannot be deleted because it still has products |
| 400 | (Spring default) | Missing or invalid request fields |

---

## Customers

### Customer fields (used by POST and PUT)

| Field | Type | Required | Example | Notes |
| --- | --- | --- | --- | --- |
| userName | string | yes | `"Reth Chhaiya"` | Max 100 characters |
| email | string | yes | `"reth@example.com"` | Must be a valid email address |
| phone | string | yes | `"012345678"` | Max 20 characters |
| password | string | yes | `"mysecret123"` | Plain-text password. 8 characters minimum, 72 bytes maximum. The server stores a BCrypt hash |

`role` is assigned by the server and is never accepted in request bodies.

### Customer response fields

| Field | Type | Example | Notes |
| --- | --- | --- | --- |
| id | number | `1` | Generated by the server |
| userName | string | `"Reth Chhaiya"` | |
| email | string | `"reth@example.com"` | |
| phone | string | `"012345678"` | |
| createdAt | string | `"2026-11-16T17:50:18.974963"` | ISO date-time, set by the server |
| role | string | `"USER"` | `ADMIN` or `USER`. Assigned by the server |

The server stores `password` as a BCrypt hash; the hash is never returned in responses.

### POST /api/customer

Create a customer. **ADMIN only.** The account is created with role `USER`; use `PUT /api/customer/{id}/role` to promote it, or `POST /api/auth/register` for public registration. Returns `201 Created`.

### POST /api/customer

Create a customer. Returns `201 Created`.

```json
{
  "userName": "Reth Chhaiya",
  "email": "reth@example.com",
  "phone": "012345678",
  "password": "mysecret123"
}
```

Response:

```json
{
  "id": 1,
  "userName": "Reth Chhaiya",
  "email": "reth@example.com",
  "phone": "012345678",
  "createdAt": "2026-11-16T17:50:18.974963",
  "role": "USER"
}
```

Error: `409` with message `Email already exist`.

### GET /api/customer

**ADMIN only.** Returns `200 OK` with an array of customers. Empty array if none exist.

```json
[
  {
    "id": 1,
    "userName": "Reth Chhaiya",
    "email": "reth@example.com",
    "phone": "012345678",
    "createdAt": "2026-11-16T17:50:18.974963",
    "role": "USER"
  }
]
```

### GET /api/customer/{id}

Returns `200 OK` with one customer. A `USER` can read only their own profile; `ADMIN` can read any profile.

Example: `GET /api/customer/1`

```json
{
  "id": 1,
  "userName": "Reth Chhaiya",
  "email": "reth@example.com",
  "phone": "012345678",
  "createdAt": "2026-11-16T17:50:18.974963",
  "role": "USER"
}
```

Error: `404` with message `Customer not found`. Also returned when a `USER` requests another customer's profile.

### PUT /api/customer/{id}

Update all fields of a customer. A `USER` can update only their own profile; `ADMIN` can update any profile. Send the same body as POST. Returns `200 OK` with the updated customer.

Example: `PUT /api/customer/1`

```json
{
  "userName": "Reth Chhaiya Jr",
  "email": "reth.jr@example.com",
  "phone": "987654321",
  "password": "newsecret123"
}
```

Response:

```json
{
  "id": 1,
  "userName": "Reth Chhaiya Jr",
  "email": "reth.jr@example.com",
  "phone": "987654321",
  "createdAt": "2026-11-16T17:50:18.974963",
  "role": "USER"
}
```

Send the plain-text password again; the server stores a new BCrypt hash. `role` cannot be changed through this endpoint.

Errors:
- `404` with message `Customer not found` (also when a `USER` targets another customer)
- `409` with message `Email already exist`

### GET /api/customer/me

Returns `200 OK` with the authenticated customer's profile.

### PUT /api/customer/me

Updates the authenticated customer's profile. Send the same body as `PUT /api/customer/{id}`.

### PUT /api/customer/{id}/role

**ADMIN only.** Change a customer's role.

```json
{
  "role": "ADMIN"
}
```

Returns `200 OK` with the updated customer. Error: `404` with message `Customer not found`.

### DELETE /api/customer/{id}

**ADMIN only.** Returns `200 OK` with an empty body. A `USER` cannot delete their own account.

Example: `DELETE /api/customer/1`

Error: `404` with message `Customer not found`.

---

## Addresses

### Address fields (used by POST and PUT)

| Field | Type | Required | Example | Notes |
| --- | --- | --- | --- | --- |
| customerId | number | yes | `1` | ID of an existing customer. A `USER` must use their own customer ID; `ADMIN` can use any |
| recipientName | string | yes | `"Reth Chhaiya"` | Max 255 characters |
| phone | string | yes | `"012345678"` | Max 20 characters |
| addressLine | string | yes | `"Street 1, Sangkat 2"` | Max 255 characters |
| city | string | yes | `"Phnom Penh"` | Max 100 characters |
| province | string | yes | `"Phnom Penh"` | Max 100 characters |
| isDefault | boolean | no | `true` | Defaults to `false` on create. On update, omit it to keep the current value. Setting it to `true` unsets the customer's previous default address |

### Address response fields

| Field | Type | Example | Notes |
| --- | --- | --- | --- |
| id | number | `1` | Generated by the server |
| customerId | number | `1` | |
| recipientName | string | `"Reth Chhaiya"` | |
| phone | string | `"012345678"` | |
| addressLine | string | `"Street 1, Sangkat 2"` | |
| city | string | `"Phnom Penh"` | |
| province | string | `"Phnom Penh"` | |
| isDefault | boolean | `true` | A customer has at most one default address. Deleting the default promotes the remaining address with the lowest id |

### POST /api/address

Create an address for the authenticated `USER`, or for any customer when called by an `ADMIN`. Returns `201 Created`.

```json
{
  "customerId": 1,
  "recipientName": "Reth Chhaiya",
  "phone": "012345678",
  "addressLine": "Street 1, Sangkat 2",
  "city": "Phnom Penh",
  "province": "Phnom Penh",
  "isDefault": true
}
```

Response:

```json
{
  "id": 1,
  "customerId": 1,
  "recipientName": "Reth Chhaiya",
  "phone": "012345678",
  "addressLine": "Street 1, Sangkat 2",
  "city": "Phnom Penh",
  "province": "Phnom Penh",
  "isDefault": true
}
```

Errors:
- `403` when a `USER` uses another customer's `customerId`
- `404` with message `Customer not found` (`ADMIN` only)

### GET /api/address

Returns `200 OK` with an array of addresses. Empty array if none exist. A `USER` only ever receives their own addresses; `ADMIN` receives all addresses or filters by `customerId`.

Query parameters:

| Parameter | Type | Default | Example | Notes |
| --- | --- | --- | --- | --- |
| customerId | number | not set | `1` | `ADMIN` only. When set, only addresses belonging to this customer are returned. Ignored for `USER` |

Examples:
- `GET /api/address`
- `GET /api/address?customerId=1` (`ADMIN`)

```json
[
  {
    "id": 1,
    "customerId": 1,
    "recipientName": "Reth Chhaiya",
    "phone": "012345678",
    "addressLine": "Street 1, Sangkat 2",
    "city": "Phnom Penh",
    "province": "Phnom Penh",
    "isDefault": true
  }
]
```

### GET /api/address/{id}

Returns `200 OK` with one address. A `USER` can read only their own addresses; `ADMIN` can read any.

Example: `GET /api/address/1`

```json
{
  "id": 1,
  "customerId": 1,
  "recipientName": "Reth Chhaiya",
  "phone": "012345678",
  "addressLine": "Street 1, Sangkat 2",
  "city": "Phnom Penh",
  "province": "Phnom Penh",
  "isDefault": true
}
```

Error: `404` with message `Address not found with id: 999` (also when a `USER` requests another customer's address).

### PUT /api/address/{id}

Update all fields of an address. A `USER` can update only their own addresses; `ADMIN` can update any. Send the same body as POST. Returns `200 OK` with the updated address.

Example: `PUT /api/address/1`

```json
{
  "customerId": 1,
  "recipientName": "Reth Chhaiya Jr",
  "phone": "987654321",
  "addressLine": "Street 9, Sangkat 3",
  "city": "Phnom Penh",
  "province": "Phnom Penh",
  "isDefault": false
}
```

Response:

```json
{
  "id": 1,
  "customerId": 1,
  "recipientName": "Reth Chhaiya Jr",
  "phone": "987654321",
  "addressLine": "Street 9, Sangkat 3",
  "city": "Phnom Penh",
  "province": "Phnom Penh",
  "isDefault": false
}
```

Errors:
- `404` with message `Address not found with id: 999` (also when a `USER` targets another customer's address)
- `403` when a `USER` tries to move an address to another customer
- `404` with message `Customer not found` (`ADMIN` only)

Note: if `isDefault` is omitted, the current value is kept. Setting it to `true` unsets the customer's previous default address.

### DELETE /api/address/{id}

Returns `200 OK` with an empty body. A `USER` can delete only their own addresses; `ADMIN` can delete any.

If the deleted address was the default, the remaining address with the lowest id for that customer becomes the new default.

Example: `DELETE /api/address/1`

Error: `404` with message `Address not found with id: 999` (also when a `USER` targets another customer's address).

---

## Categories

`GET /api/category` and `GET /api/category/{id}` are public. `POST`, `PUT`, and `DELETE` require `ADMIN`.

### Category fields (used by POST and PUT)

| Field | Type | Required | Example | Notes |
| --- | --- | --- | --- | --- |
| parentId | number or null | no | `1` | ID of the parent category. Use `null` for a top-level category |
| name | string | yes | `"T-Shirts"` | Max 255 characters |
| slug | string | yes | `"t-shirts"` | Max 255 characters, must be unique |

### Category response fields

| Field | Type | Example | Notes |
| --- | --- | --- | --- |
| id | number | `2` | Generated by the server |
| parentId | number or null | `1` | `null` for a top-level category |
| name | string | `"T-Shirts"` | |
| slug | string | `"t-shirts"` | |

### POST /api/category

Create a category. Returns `201 Created`.

Top-level category (no parent):

```json
{
  "parentId": null,
  "name": "Clothing",
  "slug": "clothing"
}
```

Child category (parent is category `1`):

```json
{
  "parentId": 1,
  "name": "T-Shirts",
  "slug": "t-shirts"
}
```

Response:

```json
{
  "id": 2,
  "parentId": 1,
  "name": "T-Shirts",
  "slug": "t-shirts"
}
```

Errors:
- `409` with message `Category slug already exists: t-shirts`
- `404` with message `Parent category not found with id: 999`
- `400` with message `A category cannot be its own parent`

### GET /api/category

Returns `200 OK` with an array of categories. Empty array if none exist.

```json
[
  {
    "id": 1,
    "parentId": null,
    "name": "Clothing",
    "slug": "clothing"
  },
  {
    "id": 2,
    "parentId": 1,
    "name": "T-Shirts",
    "slug": "t-shirts"
  }
]
```

### GET /api/category/{id}

Returns `200 OK` with one category.

Example: `GET /api/category/2`

```json
{
  "id": 2,
  "parentId": 1,
  "name": "T-Shirts",
  "slug": "t-shirts"
}
```

Error: `404` with message `Category not found with id: 999`.

### PUT /api/category/{id}

Update all fields of a category. Send the same body as POST. Returns `200 OK` with the updated category.

Example: `PUT /api/category/2`

```json
{
  "parentId": 1,
  "name": "Casual Shirts",
  "slug": "casual-shirts"
}
```

Response:

```json
{
  "id": 2,
  "parentId": 1,
  "name": "Casual Shirts",
  "slug": "casual-shirts"
}
```

Errors:
- `404` with message `Category not found with id: 999`
- `409` with message `Category slug already exists: t-shirts`
- `404` with message `Parent category not found with id: 999`
- `400` with message `A category cannot be its own parent`

Note: changing `parentId` to one of the category's own children is not checked by the API.

### DELETE /api/category/{id}

Returns `200 OK` with an empty body. Child categories are kept and their `parentId` becomes `null`.

Example: `DELETE /api/category/1`

Errors:
- `404` with message `Category not found with id: 999`
- `409` with message `Cannot delete category with id: 1 because it still has products`

---

## Products

`GET /api/product` and `GET /api/product/{id}` are public. `POST`, `PUT`, and `DELETE` require `ADMIN`.

### Product fields (used by POST and PUT)

| Field | Type | Required | Example | Notes |
| --- | --- | --- | --- | --- |
| categoryId | number | yes | `2` | ID of an existing category |
| name | string | yes | `"Cotton T-Shirt"` | Max 255 characters, unique inside the category |
| description | string | no | `"100% cotton, medium, blue"` | Max 2000 characters |
| isActive | boolean | no | `true` | Defaults to `true` on create. On update, omit it to keep the current value |

### Product response fields

| Field | Type | Example | Notes |
| --- | --- | --- | --- |
| id | number | `1` | Generated by the server |
| categoryId | number | `2` | |
| name | string | `"Cotton T-Shirt"` | |
| description | string or null | `"100% cotton, medium, blue"` | |
| isActive | boolean | `true` | |
| createdAt | string | `"2026-11-17T14:10:00.123456"` | ISO date-time, set by the server |

### POST /api/product

Create a product. Returns `201 Created`.

```json
{
  "categoryId": 2,
  "name": "Cotton T-Shirt",
  "description": "100% cotton, medium, blue",
  "isActive": true
}
```

Response:

```json
{
  "id": 1,
  "categoryId": 2,
  "name": "Cotton T-Shirt",
  "description": "100% cotton, medium, blue",
  "isActive": true,
  "createdAt": "2026-11-17T14:10:00.123456"
}
```

Errors:
- `404` with message `Category not found with id: 999`
- `409` with message `Product name already exists in this category: Cotton T-Shirt`

### GET /api/product

Returns `200 OK` with an array of products. Empty array if none exist. Products are newest first by default.

Query parameters:

| Parameter | Type | Default | Example | Notes |
| --- | --- | --- | --- | --- |
| sortBy | string | `createdAt` | `name` | Allowed: `id`, `name`, `createdAt`, `isActive` |
| direction | string | `desc` | `asc` | Allowed: `asc`, `desc` |
| active | boolean | not set | `true` | When set, only products with this `isActive` value are returned |

Examples:
- `GET /api/product` newest first
- `GET /api/product?sortBy=name&direction=asc` by name A-Z
- `GET /api/product?active=true&sortBy=createdAt&direction=desc` active products, newest first

```json
[
  {
    "id": 1,
    "categoryId": 2,
    "name": "Cotton T-Shirt",
    "description": "100% cotton, medium, blue",
    "isActive": true,
    "createdAt": "2026-11-17T14:10:00.123456"
  }
]
```

Errors:
- `400` with message `Invalid sort field: price. Allowed values: id, name, createdAt, isActive`
- `400` with message `Invalid sort direction: down. Allowed values: asc, desc`

### GET /api/product/{id}

Returns `200 OK` with one product.

Example: `GET /api/product/1`

```json
{
  "id": 1,
  "categoryId": 2,
  "name": "Cotton T-Shirt",
  "description": "100% cotton, medium, blue",
  "isActive": true,
  "createdAt": "2026-11-17T14:10:00.123456"
}
```

Error: `404` with message `Product not found with id: 999`.

### PUT /api/product/{id}

Update all fields of a product. Send the same body as POST. Returns `200 OK` with the updated product.

Example: `PUT /api/product/1`

```json
{
  "categoryId": 2,
  "name": "Cotton T-Shirt Slim Fit",
  "description": "100% cotton, large, black",
  "isActive": false
}
```

Response:

```json
{
  "id": 1,
  "categoryId": 2,
  "name": "Cotton T-Shirt Slim Fit",
  "description": "100% cotton, large, black",
  "isActive": false,
  "createdAt": "2026-11-17T14:10:00.123456"
}
```

Errors:
- `404` with message `Product not found with id: 999`
- `404` with message `Category not found with id: 999`
- `409` with message `Product name already exists in this category: Cotton T-Shirt Slim Fit`

Note: `createdAt` never changes. If `isActive` is omitted, the current value is kept.

### DELETE /api/product/{id}

Returns `200 OK` with an empty body.

Example: `DELETE /api/product/1`

Error: `404` with message `Product not found with id: 999`.

---

## Product variants

`GET /api/product-variants` and `GET /api/product-variants/{id}` are public. `POST` requires `ADMIN`. `PUT` and `DELETE` currently require only authentication, so any `USER` can call them.

### Product variant fields (used by POST and PUT)

| Field | Type | Required | Example | Notes |
| --- | --- | --- | --- | --- |
| productId | number | yes | `1` | ID of an existing product |
| sku | string | yes | `"TSHIRT-BLK-M"` | Max 100 characters, must be unique across all variants |
| variantName | string | yes | `"Black / Medium"` | Max 255 characters |
| price | number | yes | `19.99` | At least `0`. Up to 8 integer digits and 2 decimals |
| cost | number | yes | `9.50` | At least `0`. Up to 8 integer digits and 2 decimals |
| stockQuantity | integer | yes | `25` | At least `0`. No default is applied, so always send it |
| isActive | boolean | yes | `true` | No default is applied, so always send it |

### Product variant response fields

| Field | Type | Example | Notes |
| --- | --- | --- | --- |
| id | number | `1` | Generated by the server |
| productId | number | `1` | |
| sku | string | `"TSHIRT-BLK-M"` | |
| variantName | string | `"Black / Medium"` | |
| price | number | `19.99` | |
| cost | number | `9.50` | |
| stockQuantity | integer | `25` | |
| isActive | boolean | `true` | |
| createdAt | string | `"2026-11-21T10:15:30.123456"` | ISO date-time, set by the server |

### POST /api/product-variants

**ADMIN only.** Create a variant for an existing product. Returns `201 Created`.

```json
{
  "productId": 1,
  "sku": "TSHIRT-BLK-M",
  "variantName": "Black / Medium",
  "price": 19.99,
  "cost": 9.50,
  "stockQuantity": 25,
  "isActive": true
}
```

Response:

```json
{
  "id": 1,
  "productId": 1,
  "sku": "TSHIRT-BLK-M",
  "variantName": "Black / Medium",
  "price": 19.99,
  "cost": 9.50,
  "stockQuantity": 25,
  "isActive": true,
  "createdAt": "2026-11-21T10:15:30.123456"
}
```

Errors:
- `404` with message `Product-variants not found with id: 999` when `productId` does not exist
- `409` with message `SKU already exists`
- `400` (Spring default) for missing or invalid fields

### GET /api/product-variants

Public. Returns `200 OK` with an array of all variants. Empty array if none exist. There are no filtering, sorting, or pagination parameters.

```json
[
  {
    "id": 1,
    "productId": 1,
    "sku": "TSHIRT-BLK-M",
    "variantName": "Black / Medium",
    "price": 19.99,
    "cost": 9.50,
    "stockQuantity": 25,
    "isActive": true,
    "createdAt": "2026-11-21T10:15:30.123456"
  }
]
```

### GET /api/product-variants/{id}

Public. Returns `200 OK` with one variant.

Example: `GET /api/product-variants/1`

Error: `404` with message `Product-variants not found with id: 999`.

### PUT /api/product-variants/{id}

Updates all fields of a variant. Requires authentication; any `USER` or `ADMIN` can call it. Send the same body as POST. Returns `200 OK` with the updated variant. `createdAt` never changes.

Example: `PUT /api/product-variants/1`

```json
{
  "productId": 1,
  "sku": "TSHIRT-BLK-L",
  "variantName": "Black / Large",
  "price": 21.00,
  "cost": 10.00,
  "stockQuantity": 12,
  "isActive": false
}
```

Errors:
- `404` with message `Product-variants not found with id: 999` when the variant does not exist
- `400` (Spring default) for missing or invalid fields

Note: unlike POST, PUT does not check SKU uniqueness or that `productId` exists. A duplicate SKU or unknown product reaches the database and fails with a server error (`500`).

### DELETE /api/product-variants/{id}

Requires authentication; any `USER` or `ADMIN` can call it. Returns `204 No Content` with an empty body.

Example: `DELETE /api/product-variants/1`

Error: `404` with message `Product-variants not found with id: 999`.
