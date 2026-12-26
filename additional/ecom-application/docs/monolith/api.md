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
- `POST` doesn't return the created user or its id. The database assigns the id; use `GET /api/users` to find it.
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
| GET | `/api/products/search?keyword=` | none | `200` JSON array of active, in-stock products whose name contains the keyword | `400` if `keyword` is missing |
| POST | `/api/products` | `ProductRequest` | `201` created product JSON | none |
| PUT | `/api/products/{id}` | `ProductRequest` (replaces every field) | `200` updated product JSON | `404` empty body |
| DELETE | `/api/products/{id}` | none | `204` no body (sets `active` to `false`) | `404` empty body |

```bash
curl http://localhost:8080/api/products
curl -i http://localhost:8080/api/products/1
curl "http://localhost:8080/api/products/search?keyword=headphones"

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
- Search ignores case and looks at the product name only. No match returns an empty array.

## Cart: `/api/cart`

Every request needs the header `X-User-ID` with the numeric id of an existing user.

Request body (`CartItemRequest`). Both fields are required, and `quantity` must be positive:

```json
{ "productId": 1, "quantity": 3 }
```

Response body of `GET` (a list of `CartItemResponse`). `price` is the line total, and `user` and `product` are the full stored records:

```json
[
  {
    "id": 1,
    "user": {
      "id": 2, "firstName": "Priya", "lastName": "Rao", "email": "priya.rao@example.com", "phone": "2125550102",
      "role": "CUSTOMER", "address": null,
      "createdAt": "2026-12-24T10:00:00", "updatedAt": "2026-12-24T10:00:00"
    },
    "product": {
      "id": 1, "name": "Mechanical Gaming Keyboard", "description": "RGB backlit mechanical keyboard with programmable keys.",
      "price": 89.99, "stockQuantity": 75, "category": "Electronics", "imageUrl": "https://example.com/images/keyboard.jpg",
      "active": true, "createdAt": "2026-12-24T10:00:00", "updatedAt": "2026-12-24T10:00:00"
    },
    "quantity": 3,
    "price": 269.97
  }
]
```

| Method | Path | Request body | Success | Failure |
|---|---|---|---|---|
| POST | `/api/cart` | `CartItemRequest` | `201` text `Added Items to Cart` | `400` text `Product Out of Stock/Not found or User not found`, or `400` error JSON if the body is invalid |
| GET | `/api/cart` | none | `200` JSON array, empty if the cart is empty | `404` empty body if the user is unknown |
| DELETE | `/api/cart/items/{productId}` | none | `204` no body | `404` empty body if the user or product is unknown |

```bash
curl -X POST http://localhost:8080/api/cart \
  -H "Content-Type: application/json" -H "X-User-ID: 2" \
  -d '{"productId":1,"quantity":3}'

curl http://localhost:8080/api/cart -H "X-User-ID: 2"

curl -i -X DELETE http://localhost:8080/api/cart/items/1 -H "X-User-ID: 2"
```

Notes:
- Adding a product that's already in the cart increases its quantity. The total can't exceed the stock.
- `DELETE` takes the **product** id, not the cart item id. It removes the whole line, and returns `204` even if the product wasn't in the cart.
- A missing `X-User-ID` returns `400`. A value that isn't a number returns `500`.

## Orders: `/api/orders`

| Method | Path | Request body | Success | Failure |
|---|---|---|---|---|
| POST | `/api/orders` | none, needs the `X-User-ID` header | `201` order JSON | `201` with the body `null` if the user is unknown or the cart is empty |

```bash
curl -X POST http://localhost:8080/api/orders -H "X-User-ID: 2"
```

Response body (`OrderResponse`), for the cart above:

```json
{
  "id": 1,
  "totalAmount": 269.97,
  "status": "CONFIRMED",
  "items": [
    { "id": 1, "productId": 1, "quantity": 3, "price": 269.97, "subTotal": 809.91 }
  ],
  "createdAt": "2026-12-24T10:05:00",
  "updatedAt": "2026-12-24T10:05:00"
}
```

Notes:
- The order contains everything in the user's cart, and the cart is emptied afterwards.
- **`subTotal` is wrong when `quantity` is above 1**: use `price` as the line total ([service.md](service.md#known-issues-3)).
- Placing an order doesn't reduce the product's stock.

## Actuator: `/actuator`

`GET /actuator/health` and `GET /actuator/beans`. See [actuator.md](actuator.md).

## General notes

- Data is stored in PostgreSQL and survives restarts ([configuration.md](configuration.md#database--jpa)).
- There's no authentication. `X-User-ID` is trusted as sent.
- Only the cart request body is validated ([validation.md](validation.md)).
- Unhandled errors use Spring Boot's default JSON body (`timestamp`, `status`, `error`, `path`). The `404`s in the tables above have no body.
