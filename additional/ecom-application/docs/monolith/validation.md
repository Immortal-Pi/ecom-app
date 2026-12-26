# Validation

Request validation with Jakarta Bean Validation, through `spring-boot-starter-validation`.

**Status: current, for the cart only**

## How it works

Constraints go on the request DTO, and the controller parameter is marked `@Valid`:

```java
public ResponseEntity<String> addToCart(
        @RequestHeader("X-User-ID") String userId,
        @Valid @RequestBody CartItemRequest request)
```

If a constraint fails, Spring returns `400` before the service is called.

## Current constraints

| DTO | Field | Constraints | Checked by |
|---|---|---|---|
| `CartItemRequest` | `productId` | `@NotNull` | `POST /api/cart` |
| `CartItemRequest` | `quantity` | `@NotNull`, `@Positive` | `POST /api/cart` |

## Conventions

- Put constraints on request DTOs, not on entities.
- A constraint does nothing unless the controller parameter has `@Valid`.
- Rules that need the database (stock, existing user) belong in the service.

## Known issues

- `UserRequest` and `ProductRequest` have no constraints, and their controllers don't use `@Valid`. Blank names, invalid emails and negative prices are accepted.
- The `400` body is Spring Boot's default (`timestamp`, `status`, `error`, `path`), so it doesn't say which field failed. A `@RestControllerAdvice` handling `MethodArgumentNotValidException` could list the fields.
