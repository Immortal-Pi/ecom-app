# DTO Layer

DTOs (data transfer objects) define the JSON the API accepts and returns. They keep the HTTP contract separate from the JPA entities in `models/`. Entities are never sent to or received from clients.

**Status: current**

## Conventions

- DTOs live in `com.app.ecom.dto` and are plain Lombok `@Data` classes with no JPA annotations. Validation constraints go on request DTOs ([validation.md](validation.md)).
- Request bodies are named `<Resource>Request` and responses `<Resource>Response`. A nested object that is shared between the two gets its own DTO (`AddressDTO`).
- Request DTOs leave out fields the server owns: `id`, `role`, `createdAt`, `updatedAt`.
- User and product responses expose `id` as a `String`, converted with `String.valueOf(entity.getId())`. Cart and order responses use `Long`.
- Services do the mapping between entities and DTOs by hand, in private helpers (see [service.md](service.md)). Controllers only see DTOs.
- If you switch to MapStruct, add its processor to the same `annotationProcessorPaths` as Lombok (see [configuration.md](configuration.md#pom-notes)).

## Current DTOs

### `UserRequest`, the body of `POST`/`PUT /api/users`

| Field | Type |
|---|---|
| `firstName` | `String` |
| `lastName` | `String` |
| `email` | `String` |
| `phone` | `String` |
| `address` | `AddressDTO` (optional) |

### `UserResponse`

Has every field of `UserRequest`, plus `id` (`String`) and `role` (`UserRole`: `CUSTOMER` or `ADMIN`). It does not include the timestamps.

### `AddressDTO`

`street`, `city`, `state`, `country`, `zipcode`, all of type `String`. The address entity's `id` is not exposed.

### `ProductRequest`, the body of `POST`/`PUT /api/products`

| Field | Type |
|---|---|
| `name` | `String` |
| `description` | `String` |
| `price` | `BigDecimal` |
| `stockQuantity` | `Integer` |
| `category` | `String` |
| `imageUrl` | `String` |
| `active` | `Boolean` |

### `ProductResponse`

Has every field of `ProductRequest`, plus `id` (`String`). It does not include the timestamps.

### `CartItemRequest`, the body of `POST /api/cart`

| Field | Type | Constraints |
|---|---|---|
| `productId` | `Long` | `@NotNull` |
| `quantity` | `Integer` | `@NotNull`, `@Positive` |

### `CartItemResponse`

| Field | Type |
|---|---|
| `id` | `Long` |
| `user` | `User` (entity) |
| `product` | `Product` (entity) |
| `quantity` | `Integer` |
| `price` | `BigDecimal`, the line total |

### `OrderResponse`, returned by `POST /api/orders`

| Field | Type |
|---|---|
| `id` | `Long` |
| `totalAmount` | `BigDecimal` |
| `status` | `OrderStatus` |
| `items` | `List<OrderItemDTO>` |
| `createdAt`, `updatedAt` | `LocalDateTime` |

### `OrderItemDTO`

| Field | Type |
|---|---|
| `id` | `Long` |
| `productId` | `Long` |
| `quantity` | `Integer` |
| `price` | `BigDecimal`, the line total |
| `subTotal` | `BigDecimal`, see the known issues |

## Known issues

- **`CartItemResponse` contains the `User` and `Product` entities**, so `GET /api/cart` returns the user's email, phone and address with every item. Use the product fields the client needs, and drop `user`.
- `OrderItemDTO.subTotal` is `price` × `quantity`, but `price` is already the line total (see [service.md](service.md#known-issues-3)).
- `UserRequest` and `ProductRequest` have no validation ([validation.md](validation.md#known-issues)).
- `ProductRequest.active` is optional, and if it's left out the product is saved with `active = null` (see [service.md](service.md#known-issues-1)).
- The `id` type differs between responses: `String` for users and products, `Long` for cart items and orders.
- `CartItemResponse`, `OrderResponse` and `OrderItemDTO` have unused JPA and entity imports.
