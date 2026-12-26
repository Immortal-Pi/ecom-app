# History of the Monolith

What was built, in order. Taken from the git diffs, because some commit messages don't match their contents. Add a stage when a feature is finished.

| Stage | Date | Commit | Summary |
|---|---|---|---|
| 1 | 2026-11-14 | `0d18a55` | Project setup |
| 2 | 2026-11-15 | `2b591eb`, `1e08434` | Users in memory |
| 3 | 2026-11-22 | `dd2f96e` | User update, first docs |
| 4 | 2026-11-27 | `fd1f37b` | JPA with H2, layered packages, DTOs, products |
| 5 | 2026-11-28 | `1800930` | Cart, product search, validation |
| 6 | 2026-12-23 | `c01585a` | Orders, Actuator |
| 7 | December 2026 | not committed yet | PostgreSQL and Docker Compose |

## 1. Project setup

Spring Boot project with the Maven wrapper, Lombok, `EcomApplication` and the `contextLoads` test.

## 2. Users in memory

- `User` as a plain class with `id`, `firstName` and `lastName`.
- `UserController` with `GET` and `POST /api/users`, holding users in a list.
- Then `UserService` took over the list and id generation. The controller moved to `ResponseEntity` and gained `GET /api/users/{id}` with a `404`.

## 3. User update

- `PUT /api/users/{id}`.
- `fetchUser` returns `Optional` and uses streams.
- `@RequestMapping("/api/users")` as the controller's base path.
- First `README.md` and `docs/`.

The commit message says "jpa integration", but the code still used the in-memory list. JPA arrived in stage 4.

## 4. JPA, layers, DTOs and products

- Classes split into `controller`, `service`, `repository`, `models` and `dto`.
- Spring Data JPA with in-memory H2 and the H2 console. `application.properties` replaced by `application.yaml`.
- Entities `User` (with email, phone, role and timestamps), `Address` and `Product`.
- Request/response DTOs for users and products, so entities are no longer exposed there.
- Product create, read, update and soft delete.
- Postman collection.

## 5. Cart, search and validation

- `CartItem`, `CartItemRepository`, `CartService` and `CartController`: add, list and remove items, with the user taken from the `X-User-ID` header.
- Stock check when adding to the cart. Adding the same product again increases its quantity.
- `GET /api/products/search`, using a JPQL query.
- `spring-boot-starter-validation`, used on `CartItemRequest`.

## 6. Orders and Actuator

- `Order`, `OrderItem`, `OrderStatus`, `OrderRepository`, `OrderService` and `OrderController`: `POST /api/orders` turns the cart into an order and clears the cart.
- `spring-boot-starter-actuator`, exposing `health` and `beans`.
- `logging` moved to the top level of `application.yaml`, which turned on Hibernate bind-parameter tracing.

## 7. PostgreSQL and Docker Compose

- `docker-compose.yml` with PostgreSQL 14 and pgAdmin.
- The PostgreSQL driver replaced the direct H2 dependency, and the datasource points to `ecomdb`. Data now survives restarts.
- `ddl-auto: update`, now under the correct key (`spring.jpa.hibernate`).

## Not built

Authentication, exception handling (`@RestControllerAdvice`), database migrations, payments, reading or updating orders, deleting users, and automated tests beyond `contextLoads`.
