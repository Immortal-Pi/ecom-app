# API Reference

Every endpoint in the three services. For how the services call each other, see [communication.md](communication.md).

| Service | Base URL |
|---|---|
| product-service | `http://localhost:8081` |
| user-service | `http://localhost:8082` |
| order-service | `http://localhost:8083` |

The `curl` examples are for Git Bash, macOS or Linux. On Windows PowerShell, use [Postman](postman.md).

## Users: `:8082/api/users`

| Method | Path | Body | Success | Failure |
|---|---|---|---|---|
| GET | `/api/users` | none | `200` list | none |
| GET | `/api/users/{id}` | none | `200` user | `404` |
| POST | `/api/users` | user | `200` text `User added successfully` | none |
| PUT | `/api/users/{id}` | user | `200` text `User updated successfully` | `404` |

There is no `DELETE`; it returns `405 Method Not Allowed`.

Request body (`address` is optional):

```json
{
  "firstName": "Emily",
  "lastName": "Johnson",
  "email": "emily.johnson@example.com",
  "phone": "4155550104",
  "address": {
    "street": "234 Pine Street",
    "city": "San Francisco",
    "state": "CA",
    "country": "USA",
    "zipcode": "94102"
  }
}
```

Responses contain the same fields plus `id` (as text) and `role`.

```bash
curl -X POST http://localhost:8082/api/users \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Emily","lastName":"Johnson","email":"emily.johnson@example.com"}'
```

- `POST` doesn't return the new ID. Find it with `GET /api/users`.
- `PUT` replaces everything: fields you leave out become `null`, except `address`, which is kept.

## Products: `:8081/api/products`

| Method | Path | Body | Success | Failure |
|---|---|---|---|---|
| GET | `/api/products` | none | `200` list of active products | none |
| GET | `/api/products/{id}` | none | `200` product, even if soft-deleted | `404` |
| GET | `/api/products/search?keyword=` | none | `200` active, in-stock matches by name | `400` without `keyword` |
| POST | `/api/products` | product | `201` product | none |
| PUT | `/api/products/{id}` | product | `200` product | `404` |
| DELETE | `/api/products/{id}` | none | `204`, sets `active` to `false` | `404` |
| POST | `/api/products/{id}/reduce-stock?quantity=` | none | `204` | `409` |
| POST | `/api/products/{id}/restore-stock?quantity=` | none | `204` | `409` |

Request body:

```json
{
  "name": "Wireless Mouse",
  "description": "Ergonomic wireless mouse with adjustable DPI.",
  "price": 29.99,
  "stockQuantity": 120,
  "category": "Electronics",
  "imageUrl": "https://example.com/images/mouse.jpg",
  "active": true
}
```

Responses contain the same fields plus `id` (as text).

- **Always send `"active": true` when creating or updating a product.** Without it, `active` is saved as `null`, so the product is hidden from the list and can't be added to a cart.
- `PUT` replaces every field, including stock.

### Stock endpoints

These exist for order-service. You can call them by hand for testing, but nothing restricts who uses them.

- `reduce-stock` returns `409` if the product is missing, inactive or short on stock, or if the quantity is zero or negative.
- `restore-stock` returns `409` if the product is missing, or if the quantity is zero or negative. It works on inactive products.

```bash
curl -i -X POST "http://localhost:8081/api/products/6/reduce-stock?quantity=2"
```

## Cart: `:8083/api/cart`

Every request needs an `X-User-ID` header.

| Method | Path | Body | Success | Failure |
|---|---|---|---|---|
| POST | `/api/cart` | cart item | `201` text `Added Items to Cart` | `400` |
| GET | `/api/cart` | none | `200` list, empty if there's nothing in it | none |
| DELETE | `/api/cart/items/{productId}` | none | `204` | `404` if it isn't in the cart |

Request body. Both fields are required, and `quantity` must be above zero:

```json
{ "productId": 5, "quantity": 15 }
```

`GET` response. `price` is the line total, here 15 × 79.99:

```json
[
  { "id": 1, "userId": 2, "productId": 5, "quantity": 15, "price": 1199.85 }
]
```

```bash
curl -X POST http://localhost:8083/api/cart \
  -H "Content-Type: application/json" -H "X-User-ID: 2" \
  -d '{"productId":5,"quantity":15}'
```

- `POST` returns `400` with `Product Out of Stock/Not found or User not found` for an unknown user, an unknown or inactive product, or too little stock. An invalid body also gives `400`, with an error JSON.
- Adding a product again increases its quantity. The combined quantity can't exceed the stock.
- `DELETE` takes the **product** ID, not the cart item's `id`, and removes the whole line.
- `GET` doesn't check the user, so an unknown user gets an empty list.

**Compared with the monolith:** the response has `userId` and `productId` in place of the full user and product.

## Orders: `:8083/api/orders`

| Method | Path | Body | Success | Failure |
|---|---|---|---|---|
| POST | `/api/orders` | none, needs `X-User-ID` | `201` order | `400` if the cart is empty, the user is unknown, or stock is short |

```bash
curl -X POST http://localhost:8083/api/orders -H "X-User-ID: 2"
```

```json
{
  "id": 1,
  "totalAmount": 1199.85,
  "status": "CONFIRMED",
  "items": [
    { "id": 1, "productId": 5, "quantity": 15, "price": 1199.85, "subTotal": 1199.85 }
  ],
  "createdAt": "2026-12-25T21:02:00.397105",
  "updatedAt": "2026-12-25T21:02:00.397105"
}
```

- The order contains the whole cart. Stock is reduced and the cart is emptied.
- `price` and `subTotal` are both the line total.
- If it fails, the cart stays as it was, and any stock already taken is put back.
- There are no endpoints to read, update or cancel an order.

## Common responses

| Situation | Status |
|---|---|
| `X-User-ID` missing on a cart or order request | `400` |
| Adding to a cart or ordering while a needed service is down | `500` |
| Wrong HTTP method for a path | `405` |

There's no authentication: `X-User-ID` is trusted as sent.
