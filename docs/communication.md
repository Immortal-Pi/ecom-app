# Communication Between Services

order-service needs data that other services own. It asks for it with **synchronous HTTP calls**: it sends a request, waits for the answer, then decides whether to save.

## The calls

| Client method | Request | Meaning of the result |
|---|---|---|
| `UserClient.userExists(id)` | `GET /api/users/{id}` | 200 → `true`, 404 → `false` |
| `ProductClient.getProduct(id)` | `GET /api/products/{id}` | 200 → `ProductDTO`, 404 → empty `Optional` |
| `ProductClient.reduceStock(id, quantity)` | `POST /api/products/{id}/reduce-stock?quantity=` | 204 → `true`, 409 → `false` |
| `ProductClient.restoreStock(id, quantity)` | `POST /api/products/{id}/restore-stock?quantity=` | 204 → done, anything else throws |

The clients are in `order/order/src/main/java/com/ecommerce/order/client/` and use Spring's `RestClient`, which comes with the web starter.

```java
public boolean userExists(Long userId) {
    try {
        restClient.get()
                .uri("/api/users/{id}", userId)
                .retrieve()
                .toBodilessEntity();   // only the status matters
        return true;
    } catch (HttpClientErrorException.NotFound e) {
        return false;                  // user-service said 404
    }
}
```

## Finding the other service

The addresses are configuration, not code:

| Property | From the IDE (`application.yml`) | In Docker (`docker-compose.yml`) |
|---|---|---|
| `services.user.url` | `http://localhost:8082` | `SERVICES_USER_URL=http://user-service:8082` |
| `services.product.url` | `http://localhost:8081` | `SERVICES_PRODUCT_URL=http://product-service:8081` |

Spring maps the environment variable `SERVICES_USER_URL` to `services.user.url`, and it overrides the file.

## Sharing data without sharing code

order-service has its own small `ProductDTO` with only what it uses:

```java
public record ProductDTO(BigDecimal price, Integer stockQuantity, Boolean active) {}
```

Extra fields in the response are ignored, so product-service can add fields without breaking order-service. Renaming or removing one of these three **would** break it.

## "No" is not the same as "couldn't ask"

| What happens | Handling | Client sees |
|---|---|---|
| 404 or 409 from the other service | A normal "no" | `400` |
| Service down, or any other error | The exception isn't caught, so nothing is saved | `500` |

## Reducing stock safely

Reading the stock, checking it and then saving would let two orders both see "1 left" and both succeed. product-service checks and updates in one SQL statement instead:

```java
@Modifying
@Query("UPDATE products p SET p.stockQuantity = p.stockQuantity - :quantity " +
       "WHERE p.id = :id AND p.active = true AND p.stockQuantity >= :quantity")
int reduceStock(Long id, Integer quantity);
```

It returns the number of rows changed: `1` means the stock was taken, and `0` means the product is missing, inactive or short on stock.

## Undoing a failed order

`@Transactional` covers only the order database. It can't roll back a change in product-service, so `OrderService` keeps a list of what it has reduced and puts it back if something fails:

```
reduce A   ok      → remember A
reduce B   409     → restore A → return 400, cart unchanged
```

The same happens if saving the order throws. Each step having its own undo is the basic idea of the **saga pattern**. If a restore call itself fails, the error is printed to the console and the other items are still restored.

### Where the undo can still fail

- **order-service crashes** after reducing stock: nothing remembers what to restore.
- **product-service is down** when restoring: the failure is only printed, never retried.
- **The response is lost** after stock was reduced: order-service thinks the call failed and doesn't restore that item.
- **The database commit fails** after `createOrder` returns: this is outside the `try`/`catch`, so stock isn't restored.

Real systems handle these with stock reservations that expire, or messages with retries. See [known-issues.md](known-issues.md).

## Why HTTP and not events?

Adding to a cart needs an answer immediately, so a direct call is the simplest fit. The cost is that order-service can't add to a cart or place an order while the others are down. Events would suit things that can happen later, such as removing the cart of a deleted user.
