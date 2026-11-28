# API Reference

Every HTTP endpoint the application exposes. The base URL when running locally is `http://localhost:8080`.

**Status: current.** Keep this file in sync with the controllers ([controller.md](controller.md)) and DTOs ([dto.md](dto.md)). A Postman collection with these requests is in `postman/collections/ecom-monolith/` (see [testing.md](testing.md#manual-testing-with-postman)).

## Users: `/api/users`

Request body (`UserRequest`). `address` is optional:

```json
{
  "firstName": "Arjun",
  "lastName": "Patel",
  "email": "arjun.patel@example.com",
  "phone": "4155550104",
  "address": {
    "street": "456 Pine Street",
    "city": "San Francisco",
    "state": "CA",
    "country": "USA",
    "zipcode": "94102"
  }
}
```

Response body (`UserResponse`): the same fields plus `id` (a string) and `role`:

```json
{
  "id": "1",
  "firstName": "Arjun",
  "lastName": "Patel",
  "email": "arjun.patel@example.com",
  "phone": "4155550104",
  "role": "CUSTOMER",
  "address": { "street": "456 Pine Street", "city": "San Francisco", "state": "CA", "country": "USA", "zipcode": "94102" }
}
```

| Method | Path | Request body | Success | Failure |
|---|---|---|---|---|
| GET | `/api/users` | none | `200` JSON array of users | none |
| GET | `/api/users/{id}` | none | `200` user JSON | `404` empty body |
| POST | `/api/users` | `UserRequest` | `200` text `User added successfully` | none |
| PUT | `/api/users/{id}` | `UserRequest` (replaces every field) | `200` text `User updated successfully` | `404` empty body |

```bash
curl http://localhost:8080/api/users
curl -i http://localhost:8080/api/users/1

curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Arjun","lastName":"Patel","email":"arjun.patel@example.com"}'

curl -X PUT http://localhost:8080/api/users/1 \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Arjun","lastName":"Patel","email":"arjun@example.com","phone":"4155550199"}'
```

Notes:
- `POST` doesn't return the created user or its id. The database assigns ids starting at `1`.
- `role` is always `CUSTOMER` for new users and can't be changed through the API.
- `PUT` replaces every field: any field you leave out becomes `null`, except `address`, which is kept if you leave it out.

## Products: `/api/products`

Request body (`ProductRequest`):

```json
{
  "name": "Portable Power Bank",
  "description": "20000mAh portable charger with USB-C fast charging.",
  "price": 39.99,
  "stockQuantity": 50,
  "category": "Electronics",
  "imageUrl": "https://example.com/images/power-bank.jpg",
  "active": true
}
```

Response body (`ProductResponse`): the same fields plus `"id": "1"`.

| Method | Path | Request body | Success | Failure |
|---|---|---|---|---|
| GET | `/api/products` | none | `200` JSON array of **active** products | none |
| GET | `/api/products/{id}` | none | `200` product JSON (also returns soft-deleted products) | `404` empty body |
| POST | `/api/products` | `ProductRequest` | `201` created product JSON | none |
| PUT | `/api/products/{id}` | `ProductRequest` (replaces every field) | `200` updated product JSON | `404` empty body |
| DELETE | `/api/products/{id}` | none | `204` no body (sets `active` to `false`) | `404` empty body |

```bash
curl http://localhost:8080/api/products
curl -i http://localhost:8080/api/products/1

curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Portable Power Bank","price":39.99,"stockQuantity":50,"category":"Electronics","active":true}'

curl -X PUT http://localhost:8080/api/products/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Portable Power Bank","price":34.99,"stockQuantity":40,"category":"Electronics","active":true}'

curl -i -X DELETE http://localhost:8080/api/products/1
```

Notes:
- **Always send `"active": true` when creating a product.** If you leave it out, the product is saved with `active = null` and doesn't appear in `GET /api/products` (see [service.md](service.md#known-issues-1)).
- `DELETE` is a soft delete. The product stays in the database and is still returned by `GET /api/products/{id}`.

## General notes

- Data lives in an in-memory H2 database and resets when the app restarts ([configuration.md](configuration.md#database--jpa)).
- There's no authentication, no input validation, and no standard error body yet.
