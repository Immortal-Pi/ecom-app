# Service Layer

Services hold the business logic. Controllers call them, they call repositories, and they convert between DTOs ([dto.md](dto.md)) and entities ([model.md](model.md)). They don't know about HTTP.

## Conventions

**Status: current**

- Annotate the class with `@Service`, name it `<Resource>Service`, and put it in `com.app.ecom.service`.
- Inject repositories through the constructor (`private final` + `@RequiredArgsConstructor`).
- Take request DTOs and return response DTOs. Return `Optional<T>` for lookups that may find nothing, and `boolean` (or throw a custom exception) for operations that can fail on a missing record. Don't return `ResponseEntity` or `HttpStatus`, and don't return entities.
- Keep the mapping in private helpers: `update<Entity>FromRequest(entity, request)` copies request fields onto an entity (used for both create and update), and `mapTo<Entity>Response(entity)` builds the response.
- Don't use web annotations (`@RequestBody`, `@PathVariable`) on service methods. They only mean something in controllers.
- Put `@Transactional` on methods that write. Only `CartService` does this so far, at class level.
- A service may call another service (`OrderService` calls `CartService`). Avoid calls in both directions.

## Current services

### `UserService`: `src/main/java/com/app/ecom/service/UserService.java`

**Status: current**

Dependency: `UserRepository`.

| Method | Behaviour |
|---|---|
| `List<UserResponse> fetchallUsers()` | `findAll()`, each user mapped with `mapToUserResponse`. |
| `void createUser(UserRequest)` | Builds a new `User` with `updateUserFromResquest` and saves it. The database generates the id, `role` defaults to `CUSTOMER`, and the address is saved through the cascade. |
| `Optional<UserResponse> fetchUser(Long id)` | `findById(id)`, mapped to a response. |
| `boolean updateUser(Long id, UserRequest)` | Finds the user, overwrites its fields from the request and saves it. Returns `false` if there's no user with that id. |

Private helpers: `updateUserFromResquest` copies `firstName`, `lastName`, `email` and `phone`, and if the request has an address it builds a **new** `Address` from the `AddressDTO`. `mapToUserResponse` copies the fields plus `role`, turns the id into a `String`, and maps the address.

#### Known issues

- No `@Transactional` on `createUser` or `updateUser`.
- `createUser` has a stray `@RequestBody` on its parameter, and `RequestBody` is imported.
- `updateUser` is a full overwrite, so fields left out of the request become `null`. A request without `address` keeps the old address, but a request with one always creates a new `Address` row, and orphan removal deletes the old one, so the address id changes on every update.
- The address mapping is written out by hand in both directions. A small helper or MapStruct would shorten it.
- `createUser` returns nothing, so the controller can't send back the created user.
- The helper name has a typo: `updateUserFromResquest`.

### `ProductService`: `src/main/java/com/app/ecom/service/ProductService.java`

**Status: current**

Dependency: `ProductRepository`.

| Method | Behaviour |
|---|---|
| `ProductResponse createProduct(ProductRequest)` | Builds a new `Product` with `updateProductFromRequest`, saves it, and returns the saved product as a response (with its generated id). |
| `Optional<ProductResponse> updateProduct(Long id, ProductRequest)` | Finds the product, overwrites every field from the request, saves it and returns it. Empty if the id is unknown. |
| `Optional<ProductResponse> fetchProduct(Long id)` | `findById(id)`, mapped to a response. Soft-deleted products are included. |
| `List<ProductResponse> fetchallProducts()` | `findByActiveTrue()`: only products with `active = true`. |
| `List<ProductResponse> searchProducts(String keyword)` | Active products with stock above 0 whose name contains the keyword, ignoring case. An empty keyword matches all of them. |
| `boolean deleteProduct(Long id)` | **Soft delete:** sets `active = false` and saves. Returns `false` if the id is unknown. The row stays in the database. |

#### Known issues

- No `@Transactional` on the write methods.
- Unused imports: `org.apache.catalina.mapper.Mapper` (a Tomcat internal class) and `UserResponse`.
- `updateProductFromRequest` copies `active` from the request without a null check. A `POST` without `"active"` saves `active = null`, which overrides the entity default of `true`, so the new product doesn't show up in `GET /api/products`.
- `updateProduct` is a full overwrite, so fields left out of the request become `null`.
- `fetchProduct` still returns soft-deleted products, while the list endpoint hides them. Deleting a product that's already deleted returns `204` again.

### `CartService`: `src/main/java/com/app/ecom/service/CartService.java`

**Status: current**

Dependencies: `ProductRepository`, `CartItemRepository`, `UserRepository`. The class is `@Transactional` (from `jakarta.transaction`). User ids arrive as a `String` and are converted with `Long.valueOf`.

| Method | Behaviour |
|---|---|
| `boolean addToCart(String userId, CartItemRequest)` | Returns `false` if the product is unknown, there isn't enough stock, or the user is unknown. If the product is already in the cart, adds to its quantity (checking the new total against stock). Otherwise creates a `CartItem`. |
| `boolean deleteItemFromCart(String userId, Long productId)` | Removes the product from the cart. Returns `false` if the user or product is unknown. |
| `Optional<List<CartItemResponse>> fetchallItems(String userId)` | The user's cart. Empty `Optional` if the user is unknown, empty list if the cart is empty. |
| `void clearCart(String userId)` | Deletes every item in the user's cart. Called by `OrderService`. |

`CartItem.price` is the **line total** (unit price × quantity), worked out when the item is added.

#### Known issues

- `mapToCartItemResponse` puts the `User` and `Product` entities in the response ([dto.md](dto.md#known-issues)).
- `deleteItemFromCart` returns `true` even if the product wasn't in the cart.
- `addToCart` doesn't check `active`, so soft-deleted products can be added.
- A product saved without `stockQuantity` or `price` causes a `NullPointerException` in `addToCart`.
- A `userId` that isn't a number throws `NumberFormatException`, which becomes a `500`.
- The line price isn't refreshed if the product's price changes later.
- Unused imports: `AddressDTO`, `UserResponse`, `Collectors`.

### `OrderService`: `src/main/java/com/app/ecom/service/OrderService.java`

**Status: current**

Dependencies: `CartService`, `UserRepository`, `OrderRepository`.

| Method | Behaviour |
|---|---|
| `Optional<OrderResponse> createOrder(String userId)` | Turns the user's cart into an order: adds up the line prices, saves an `Order` with status `CONFIRMED` and its `OrderItem`s, clears the cart and returns the order. Empty if the user is unknown or the cart is empty. |

#### Known issues

- **`subTotal` is wrong for quantities above 1.** `mapToOrderResponse` multiplies `price` by the quantity, but `price` is copied from the cart and is already the line total. Three items at 10.00 give `price` 30.00 and `subTotal` 90.00. `totalAmount` is correct.
- **`createOrder` isn't `@Transactional`.** Saving the order and clearing the cart are separate transactions, so a failure in between leaves an order and a full cart.
- **Stock is never reduced or checked again**, so the same stock can be sold repeatedly.
- Orders start as `CONFIRMED`, with no payment step.
- Unused import: `Collectors`.
