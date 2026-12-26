# Architecture

The system diagram is in the [root README](../README.md#architecture). This page covers what's inside it.

## Services

| Service | Folder | Port | Database | Endpoints | Calls |
|---|---|---|---|---|---|
| user-service | `user/user` | 8082 | `userdb` | `/api/users` | none |
| product-service | `product/product` | 8081 | `product` | `/api/products` | none |
| order-service | `order/order` | 8083 | `order` | `/api/cart`, `/api/orders` | user-service, product-service |

Each is a separate Maven project with its own `pom.xml`, `application.yml` and `Dockerfile`. They share no code.

## Layers inside a service

```
HTTP request
   ▼
Controller    routes, status codes
   ▼
Service       business rules, DTO <-> entity mapping
   ├──► Client        HTTP calls to other services (order-service only)
   ▼
Repository    Spring Data JPA
   ▼
The service's own database
```

These are the monolith's layers, plus **clients**. The [monolith's layer rules](../additional/ecom-application/docs/monolith/architecture.md#layers) still apply: controllers don't touch repositories, and services don't return HTTP types.

## Packages

```
com.ecommerce.user        controller, services, repository, models, dto
com.ecommerce.product     controller, service,  repository, model,  dto
com.ecommerce.order       controller, service,  repository, model,  dto, client
```

The names aren't fully consistent: user-service uses `services` and `models`, the others `service` and `model`.

## Main classes

| Class | Responsibility |
|---|---|
| `UserService` | Create, read and update users and their address |
| `ProductService` | Product CRUD, soft delete, search, reduce and restore stock |
| `CartService` | Check the user and product, then add, list or remove cart items |
| `OrderService` | Turn a cart into an order, reduce stock, undo on failure |
| `UserClient` | Calls user-service |
| `ProductClient` | Calls product-service |

Dependencies are injected through constructors: `private final` fields with Lombok's `@RequiredArgsConstructor`. The clients write their constructor by hand because it takes the base URL from configuration.

## Request flows

### Add to cart: `POST /api/cart`

`CartController.addToCart` → `CartService.addToCart`:

1. Get the product from product-service. Stop if it's missing, not active, or has less stock than requested.
2. Ask user-service whether the user exists. Stop if not.
3. If the product is already in the cart, add the quantities and check the **combined** quantity against stock.
4. Save the item with `price` = unit price × quantity.

Success is `201`. Any failed check is `400`. This only checks stock; it doesn't reserve it.

### Place an order: `POST /api/orders`

`OrderController.createOrder` → `OrderService.createOrder` (`@Transactional`):

1. Read the cart. Stop if it's empty.
2. Check that the user still exists.
3. Reduce stock for each item. If one fails, restore the earlier ones and stop.
4. Save an order with status `CONFIRMED` and one `OrderItem` per cart item.
5. Clear the cart.

An error in steps 3 to 5 also restores the stock. See [communication.md](communication.md#undoing-a-failed-order).

### Users and products

These work as they did in the monolith; see its [request flow tables](../additional/ecom-application/docs/monolith/architecture.md#request-flow). The stock endpoints are new.

## Tests

Each service has only the generated `contextLoads` test, which needs its database running. Everything else is tested by hand with [Postman](postman.md).
