# From Monolith to Microservices

How the project started as one application and became three services.

## 1. The monolith

The original is in [`additional/ecom-application`](../additional/ecom-application/README.md): one Spring Boot application on port 8080 with one PostgreSQL database, `ecomdb`. It was built in stages: users in memory, then JPA and products, then the cart, orders, and finally PostgreSQL in Docker. The full story is in the [monolith history](../additional/ecom-application/docs/monolith/history.md).

Every feature lived in one process and one database, so checking a user or product was a simple repository call:

```java
Optional<User> userOpt = userRepository.findById(Long.valueOf(userId));
if (userOpt.isEmpty())
    return false;
```

## 2. Choosing where to split

The [monolith's dependencies](../additional/ecom-application/docs/monolith/README.md#how-the-features-depend-on-each-other) showed the natural lines:

| Service | Took over | Why |
|---|---|---|
| **user-service** | Users and addresses | Depends on nothing else |
| **product-service** | Products and stock | Depends on nothing else |
| **order-service** | Cart and orders | An order is made from a cart, so they change together |

Keeping the cart and orders together means saving an order and clearing the cart can still be one database transaction.

## 3. What changed in the code

| | Monolith | Microservices |
|---|---|---|
| Applications | 1, port 8080 | 3, ports 8081 to 8083 |
| Databases | `ecomdb` | `userdb`, `product`, `order` |
| Package | `com.app.ecom` | `com.ecommerce.user`, `.product`, `.order` |
| Link from cart to user and product | `@ManyToOne` with foreign keys | Plain `Long userId`, `Long productId` |
| Checking a user | `userRepository.findById()` | `userClient.userExists()` over HTTP |
| Checking a product | `productRepository.findById()` | `productClient.getProduct()` over HTTP |
| Product data | The `Product` entity | `ProductDTO`, with only the fields order-service needs |
| Undoing a failed order | One database, so a transaction could cover it | Stock must be put back with another HTTP call |

`CartItem` before and after:

```java
// Monolith
@ManyToOne
@JoinColumn(name = "user_id", nullable = false)
private User user;

// order-service
private Long userId;
```

## 4. What the split broke, and how it was fixed

Right after the split, the repository checks were commented out because order-service could no longer see the user or product tables. The services ran, but nothing was validated.

| Problem | Fix |
|---|---|
| Any `X-User-ID` was accepted, even for users that don't exist | `UserClient` asks user-service first |
| Any product ID was accepted, and stock was ignored | `ProductClient` fetches the product, then checks `active` and `stockQuantity` |
| Every cart item was priced at a placeholder `1000.00` | The real price comes from product-service |
| Adding more of an item priced only the newly added quantity | The price uses the combined quantity |
| `subTotal` multiplied by quantity twice (also in the monolith) | `subTotal` is now the line total |
| An empty cart returned `201` with a `null` body (also in the monolith) | Returns `400` |
| Saving the order and clearing the cart were separate transactions (also in the monolith) | `createOrder` is `@Transactional` |
| Orders never reduced stock (also in the monolith) | A `reduce-stock` endpoint, called when an order is placed |
| Reducing stock can succeed for one product and fail for the next | A `restore-stock` endpoint puts back what was taken |

How these work is in [communication.md](communication.md).

## 5. Running it together

At first each service was started from the IDE, with only Postgres and pgAdmin in Docker. Each service then got a `Dockerfile`, and `docker-compose.yml` now starts all of them. See [docker.md](docker.md).

## What this showed

- **Splitting the code is the easy part.** The harder part is replacing what a shared database gave for free: joins, foreign keys and transactions.
- **"Not found" and "couldn't check" are different.** If user-service is down, order-service must not save anything.
- **A transaction covers one database.** Across services, you need an explicit undo.
- **`localhost` means something different in a container.** Services find each other by Compose service name.

## Where the older copy fits

`additional/ecom-application/ecom-microservices/` is a snapshot from just after the split, before section 4 was done. It's useful for comparing before and after, but shouldn't be edited or run as the current version.
