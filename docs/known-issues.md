# Known Issues and Next Steps

What the microservices don't do yet. Remove an item when it's fixed, and add new ones you find.

## Behaviour

| Issue | Effect |
|---|---|
| **Orders use the price from when the item was added to the cart** | If a price changes before checkout, the customer pays the old one |
| **Every failed cart or order check returns `400`** | The client can't tell a missing user from low stock |
| **A service being down returns `500`** | `503` would describe it better |
| **No `DELETE /api/users/{id}`** | Returns `405` |
| **Orders can't be read, updated or cancelled** | `POST` is the only order endpoint |
| Products created without `active` are hidden | `active` is saved as `null` |
| Only the cart request is validated | Users and products accept empty or negative values |

## Reliability

| Issue | Effect |
|---|---|
| **The clients set no timeouts** | A slow service can hold up order-service |
| **Stock undo isn't guaranteed** | A crash or lost response can leave stock too low ([details](communication.md#where-the-undo-can-still-fail)) |
| HTTP calls run inside database transactions | A slow call also keeps a database connection busy |
| Nothing prevents duplicate cart rows | Two simultaneous "add" requests can create two rows for one product |
| No retries or circuit breakers | A brief outage fails the request |

## Security

- There's no authentication. Anyone can send any `X-User-ID`.
- The stock endpoints are open to everyone.
- The database password is committed, which is acceptable only for local use.

## Code and setup

- Tests: only `contextLoads` in each service.
- Schema changes rely on `ddl-auto: update`, with no migrations.
- One Postgres login can reach all three databases.
- `spring-boot-h2console` is left over in each `pom.xml`.
- Some Postman requests need correcting ([list](postman.md#requests-to-correct-first)).
- Commented-out monolith code remains in `CartService`.

## Suggested order

1. Clearer errors: a `@RestControllerAdvice` returning 404, 409 and 503
2. Timeouts on `UserClient` and `ProductClient`
3. Refresh the price at checkout
4. Unit tests for `CartService` and `OrderService` with mocked clients
5. An API gateway, so clients use one address, with authentication there
6. Service discovery, replacing fixed URLs
7. Messaging, for reliable undo and for events such as "user deleted"
