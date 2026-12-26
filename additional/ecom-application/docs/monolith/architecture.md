# Architecture

How the monolith is put together: its layers, what each one does, and how a request moves through them.

## Layers

**Status: current**

```
HTTP client
   │  JSON (request/response DTOs)
   ▼
Controller   (@RestController)   HTTP handling: routes, request/response, status codes
   │  DTOs
   ▼
Service      (@Service)          business logic, DTO ↔ entity mapping
   │  entities
   ▼
Repository   (JpaRepository)     database access through entities
   │  Hibernate / JPA
   ▼
Database     (PostgreSQL)        runs in Docker, data survives restarts
```

| Layer | Handles | Must not |
|---|---|---|
| Controller ([controller.md](controller.md)) | URL mapping, reading path variables, headers and request bodies, choosing HTTP status codes, building `ResponseEntity` | Contain business logic, call repositories, or expose entities |
| Service ([service.md](service.md)) | Business rules (soft delete, stock check, order totals), mapping DTOs to entities and back, calling repositories and other services | Use HTTP types (`ResponseEntity`, `HttpStatus`, `@RequestBody`) |
| DTO ([dto.md](dto.md)) | The JSON contract of the API, and its validation constraints ([validation.md](validation.md)) | Carry JPA annotations or logic |
| Repository ([repository.md](repository.md)) | Reading and writing entities with Spring Data JPA (`save`, `findById`, derived queries) | Contain business logic, or use hand-written SQL when a derived query or JPQL works |
| Model ([model.md](model.md)) | JPA entities and their mapping to tables | Depend on controllers, services or DTOs |

One place breaks these rules today: `CartItemResponse` contains the `User` and `Product` entities (see [dto.md](dto.md#known-issues)).

## Request flow

### Users

| Request | Flow |
|---|---|
| `GET /api/users` | `UserController.getAllUsers()` → `UserService.fetchallUsers()` → `userRepository.findAll()` → mapped to `List<UserResponse>` → `200` |
| `GET /api/users/{id}` | `UserController.getAllUsers(long id)` → `UserService.fetchUser(id)` → `findById` → `Optional<UserResponse>` → `200` or `404` |
| `POST /api/users` | `UserController.createUsers(UserRequest)` → `UserService.createUser` maps the request to a new `User` (and `Address`) → `save` → `200` `"User added successfully"` |
| `PUT /api/users/{id}` | `UserController.updateUsers(id, UserRequest)` → `UserService.updateUser` → `findById`, overwrite the fields, `save` → `true`/`false` → `200` `"User updated successfully"` or `404` |

### Products

| Request | Flow |
|---|---|
| `GET /api/products` | `ProductController.getAllProducts()` → `ProductService.fetchallProducts()` → `productRepository.findByActiveTrue()` → `200` |
| `GET /api/products/{id}` | `getProduct(id)` → `fetchProduct(id)` → `findById` → `200` or `404` |
| `GET /api/products/search?keyword=` | `searchProducts(keyword)` → `ProductService.searchProducts` → `productRepository.searchProducts(keyword)` (JPQL) → `200` |
| `POST /api/products` | `createProduct(ProductRequest)` → `ProductService.createProduct` → `save` → `201` + `ProductResponse` |
| `PUT /api/products/{id}` | `updateProduct(id, ProductRequest)` → `ProductService.updateProduct` → `Optional<ProductResponse>` → `200` or `404` |
| `DELETE /api/products/{id}` | `deleteProduct(id)` → `ProductService.deleteProduct` sets `active = false` and saves (soft delete) → `204` or `404` |

### Cart

The user comes from the `X-User-ID` header.

| Request | Flow |
|---|---|
| `POST /api/cart` | `@Valid` check → `CartController.addToCart` → `CartService.addToCart`: find product, check stock, find user, then create the `CartItem` or increase its quantity → `201` or `400` |
| `GET /api/cart` | `fetchallItems(userId)` → `CartService.fetchallItems` → `cartItemRepository.findByUser` → `200`, or `404` for an unknown user |
| `DELETE /api/cart/items/{productId}` | `removeFromCart` → `CartService.deleteItemFromCart` → `deleteByUserAndProduct` → `204`, or `404` for an unknown user or product |

### Orders

`POST /api/orders` → `OrderController.createOrder(userId)` → `OrderService.createOrder`:

1. Read the cart through `CartService.fetchallItems`. Stop with an empty result if the user is unknown or the cart is empty.
2. Load the user and add up the cart prices.
3. Build an `Order` with status `CONFIRMED` and one `OrderItem` per cart item, then save it (items are saved through the cascade).
4. Clear the cart through `CartService.clearCart`.
5. Return `201` + `OrderResponse`.

Full endpoint details: [api.md](api.md).

## Package layout

**Status: current.** Component scanning picks up the sub-packages because `EcomApplication` sits in the root package `com.app.ecom`.

```
src/main/java/com/app/ecom/
├── EcomApplication.java          Spring Boot entry point (@SpringBootApplication)
├── controller/
│   ├── UserController.java       /api/users
│   ├── ProductController.java    /api/products
│   ├── CartController.java       /api/cart
│   └── OrderController.java      /api/orders
├── service/
│   ├── UserService.java
│   ├── ProductService.java
│   ├── CartService.java
│   └── OrderService.java         also calls CartService
├── repository/
│   ├── UserRepository.java       JpaRepository<User, Long>
│   ├── ProductRepository.java    JpaRepository<Product, Long>
│   ├── CartItemRepository.java   JpaRepository<CartItem, Long>
│   └── OrderRepository.java      JpaRepository<Order, Long>
├── models/
│   ├── User.java                 @Entity, one-to-one with Address
│   ├── Address.java              @Entity
│   ├── Product.java              @Entity
│   ├── CartItem.java             @Entity, many-to-one to User and Product
│   ├── Order.java                @Entity, many-to-one to User, one-to-many OrderItem
│   ├── OrderItem.java            @Entity, many-to-one to Product and Order
│   ├── UserRole.java             enum CUSTOMER, ADMIN
│   └── OrderStatus.java          enum PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED
└── dto/
    ├── UserRequest.java, UserResponse.java, AddressDTO.java
    ├── ProductRequest.java, ProductResponse.java
    ├── CartItemRequest.java, CartItemResponse.java
    └── OrderResponse.java, OrderItemDTO.java
```

**Planned:** an `exception/` package with a `@RestControllerAdvice` and custom exceptions, for standard error responses.

If you move packages, update this section and the overview in [CLAUDE.md](../../CLAUDE.md).

## Dependency injection

Beans are wired through their constructors. Each class declares `private final` dependencies (`UserService userService`, `UserRepository userRepository`, ...) and uses Lombok's `@RequiredArgsConstructor` to generate the constructor. Use the same pattern for new beans and avoid `@Autowired` on fields.
