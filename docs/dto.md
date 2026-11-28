# DTO Layer

DTOs (data transfer objects) define the JSON the API accepts and returns. They keep the HTTP contract separate from the JPA entities in `models/`. Entities are never sent to or received from clients.

**Status: current**

## Conventions

- DTOs live in `com.app.ecom.dto` and are plain Lombok `@Data` classes with no JPA or validation annotations.
- Request bodies are named `<Resource>Request` and responses `<Resource>Response`. A nested object that is shared between the two gets its own DTO (`AddressDTO`).
- Request DTOs leave out fields the server owns: `id`, `role`, `createdAt`, `updatedAt`.
- Response DTOs expose `id` as a `String`, converted with `String.valueOf(entity.getId())`.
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

## Known issues

- There is no validation (`@NotBlank`, `@Email`, `@Positive`, ...) because `spring-boot-starter-validation` isn't added and controllers don't use `@Valid`.
- `ProductRequest.active` is optional, and if it's left out the product is saved with `active = null` (see [service.md](service.md#known-issues-1)).
