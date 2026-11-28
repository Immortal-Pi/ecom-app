# Controller Layer

Controllers are the HTTP entry point. They map URLs to methods, turn JSON into DTOs and back, call the service layer, and choose the HTTP status code. They contain no business logic.

## Conventions

**Status: current**

- Annotate the class with `@RestController` and set a base path with `@RequestMapping("/api/<resource>")`. Use plural resource names (`/api/users`, `/api/products`).
- Put controllers in `com.app.ecom.controller`.
- Use `@GetMapping`, `@PostMapping`, `@PutMapping` and `@DeleteMapping` instead of `@RequestMapping(method = ...)`.
- Inject dependencies through the constructor: declare `private final` fields and add Lombok's `@RequiredArgsConstructor`.
- Accept and return DTOs (`<Resource>Request` and `<Resource>Response`, see [dto.md](dto.md)), never entities.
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
| `createProduct(ProductRequest)` | `POST /api/products` | `productService.createProduct(request)` | `201` + `ProductResponse` |
| `updateProduct(Long id, ProductRequest)` | `PUT /api/products/{id}` | `productService.updateProduct(id, request)` | `200` + `ProductResponse`, or `404` |
| `deleteProduct(Long id)` | `DELETE /api/products/{id}` | `productService.deleteProduct(id)` | `204`, or `404` (soft delete) |

#### Known issues

- Unused import `com.app.ecom.dto.UserResponse`.

### Known issues in both controllers

- `404` responses have an empty body with no error message. A `@RestControllerAdvice` could standardise error responses.
- The request bodies aren't validated (`@Valid` and Jakarta Bean Validation aren't set up).

Request and response examples are in [api.md](api.md).

## Adding a new controller

1. Create `<Resource>Controller` in `controller/` with `@RestController` and `@RequestMapping("/api/<resources>")`.
2. Inject the matching service through the constructor, and use request and response DTOs.
3. Add a section for it here, and add its endpoints to [api.md](api.md) and to the endpoint table in [../README.md](../README.md).
