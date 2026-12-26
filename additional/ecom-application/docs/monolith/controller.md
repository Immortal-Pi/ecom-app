# Controller Layer

Controllers are the HTTP entry point. They map URLs to methods, turn JSON into DTOs and back, call the service layer, and choose the HTTP status code. They contain no business logic.

## Conventions

**Status: current**

- Annotate the class with `@RestController` and set a base path with `@RequestMapping("/api/<resource>")`. Use plural resource names (`/api/users`, `/api/products`). `/api/cart` is singular because a user has one cart.
- Put controllers in `com.app.ecom.controller`.
- Use `@GetMapping`, `@PostMapping`, `@PutMapping` and `@DeleteMapping` instead of `@RequestMapping(method = ...)`.
- Inject dependencies through the constructor: declare `private final` fields and add Lombok's `@RequiredArgsConstructor`.
- Accept and return DTOs (`<Resource>Request` and `<Resource>Response`, see [dto.md](dto.md)), never entities.
- Endpoints that act for a user read the id from the `X-User-ID` header (`@RequestHeader("X-User-ID") String userId`). It stands in for authentication, which does not exist yet.
- Add `@Valid` to request bodies whose DTO has constraints ([validation.md](validation.md)).
- Return `ResponseEntity<T>` so the status code is explicit.
- Turn an `Optional` from the service into `200` or `404` like this:
  ```java
  return productService.fetchProduct(id)
          .map(ResponseEntity::ok)
          .orElseGet(() -> ResponseEntity.notFound().build());
  ```
- A create returns `201 Created` with the created resource, as `ProductController` does. A delete returns `204 No Content`, or `404`.
- Don't keep state in the controller. Controllers are singletons, so any field is shared by every request.
- Call services only, never repositories (see [architecture.md](architecture.md)).

## Current controllers

### `UserController`: `src/main/java/com/app/ecom/controller/UserController.java`

**Status: current**

Base path: `/api/users`. Dependency: `UserService`.

| Method | Mapping | Calls | Returns |
|---|---|---|---|
| `getAllUsers()` | `GET /api/users` | `userService.fetchallUsers()` | `200` + `List<UserResponse>` |
| `getAllUsers(long id)` | `GET /api/users/{id}` | `userService.fetchUser(id)` | `200` + `UserResponse`, or `404` with an empty body |
| `createUsers(UserRequest)` | `POST /api/users` | `userService.createUser(request)` | `200` + `"User added successfully"` |
| `updateUsers(long id, UserRequest)` | `PUT /api/users/{id}` | `userService.updateUser(id, request)` | `200` + `"User updated successfully"`, or `404` |

#### Known issues

- Unused imports (`User`, `ArrayList`) and blocks of commented-out code are left over from the in-memory version.
- The GET-by-id method is named `getAllUsers` (an overload). `getUserById` would describe it better.
- `POST` returns `200` with a text message. REST convention is `201 Created` with the created `UserResponse`, which is what `ProductController` does.
- `PUT` returns a text message instead of the updated user.
- There is no `DELETE /api/users/{id}`.

### `ProductController`: `src/main/java/com/app/ecom/controller/ProductController.java`

**Status: current**

Base path: `/api/products`. Dependency: `ProductService`.

| Method | Mapping | Calls | Returns |
|---|---|---|---|
| `getAllProducts()` | `GET /api/products` | `productService.fetchallProducts()` | `200` + `List<ProductResponse>` (active products only) |
| `getProduct(Long id)` | `GET /api/products/{id}` | `productService.fetchProduct(id)` | `200` + `ProductResponse`, or `404` |
| `searchProducts(String keyword)` | `GET /api/products/search?keyword=` | `productService.searchProducts(keyword)` | `200` + `List<ProductResponse>` (active and in stock) |
| `createProduct(ProductRequest)` | `POST /api/products` | `productService.createProduct(request)` | `201` + `ProductResponse` |
| `updateProduct(Long id, ProductRequest)` | `PUT /api/products/{id}` | `productService.updateProduct(id, request)` | `200` + `ProductResponse`, or `404` |
| `deleteProduct(Long id)` | `DELETE /api/products/{id}` | `productService.deleteProduct(id)` | `204`, or `404` (soft delete) |

#### Known issues

- Unused imports `UserResponse` and `javax.swing.text.html.HTML`.

### `CartController`: `src/main/java/com/app/ecom/controller/CartController.java`

**Status: current**

Base path: `/api/cart`. Dependency: `CartService`. Every method takes the `X-User-ID` header.

| Method | Mapping | Calls | Returns |
|---|---|---|---|
| `addToCart(String userId, CartItemRequest)` | `POST /api/cart` | `cartService.addToCart(userId, request)` | `201` + `"Added Items to Cart"`, or `400` + `"Product Out of Stock/Not found or User not found"` |
| `fetchallItems(String userId)` | `GET /api/cart` | `cartService.fetchallItems(userId)` | `200` + `List<CartItemResponse>`, or `404` if the user is unknown |
| `removeFromCart(String userId, Long productId)` | `DELETE /api/cart/items/{productId}` | `cartService.deleteItemFromCart(userId, productId)` | `204`, or `404` if the user or product is unknown |

#### Known issues

- Unused import `CartItemRepository`, and a block of commented-out code in `removeFromCart`.
- One `400` message covers three different problems: no stock, unknown product and unknown user.

### `OrderController`: `src/main/java/com/app/ecom/controller/OrderController.java`

**Status: current**

Base path: `/api/orders`. Dependency: `OrderService`.

| Method | Mapping | Calls | Returns |
|---|---|---|---|
| `createOrder(String userId)` | `POST /api/orders` | `orderService.createOrder(userId)` | `201` + `OrderResponse` |

#### Known issues

- **An empty cart or unknown user still returns `201`, with the body `null`.** The method wraps the `Optional` in the response instead of turning an empty one into an error status.
- Unused imports `OrderRepository` and `NoArgsConstructor`.
- There are no endpoints to read orders or change their status.

### Known issues in all controllers

- `404` responses have an empty body with no error message. A `@RestControllerAdvice` could standardise error responses.
- Only `POST /api/cart` validates its body ([validation.md](validation.md)).
- `X-User-ID` is trusted as sent, so any caller can act as any user. A value that isn't a number causes a `500`.

Request and response examples are in [api.md](api.md).

## Adding a new controller

1. Create `<Resource>Controller` in `controller/` with `@RestController` and `@RequestMapping("/api/<resources>")`.
2. Inject the matching service through the constructor, and use request and response DTOs.
3. Add a section for it here, and add its endpoints to [api.md](api.md) and to the endpoint table in [README.md](../../README.md).
