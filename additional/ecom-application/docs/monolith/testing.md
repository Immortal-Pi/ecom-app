# Testing

The tests that exist today and how each layer should be tested.

## Current tests

**Status: current**

| Test | What it checks |
|---|---|
| `src/test/java/com/app/ecom/EcomApplicationTests.java` → `contextLoads` | `@SpringBootTest`: the whole Spring context starts, including JPA against the PostgreSQL database `ecomdb` |

Commands are in [configuration.md](configuration.md#commands) (`./mvnw test`, `-Dtest=Class#method`).

**The database must be running** before `test` or `package` ([first-time setup](configuration.md#first-time-setup)). The test uses the same `ecomdb` as the app, so a future test that writes data would change your development data.

## Manual testing with Postman

**Status: current**

A Postman collection, `ecom-monolith`, is checked in under `postman/collections/ecom-monolith/`. `.postman/resources.yaml` links it to a Postman workspace. All the requests target `http://localhost:8080`, so start the app first (`./mvnw spring-boot:run`). If you add or change an endpoint, update the matching request.

| Folder | Requests |
|---|---|
| `users/` | Create User, get, update user, examples (sample bodies) |
| `products/` | Create, update, search, examples (sample bodies) |
| `cart/` | add, allICartIems, delete |
| `order/` | place order |
| top level | loggingConfigActuator, actuatorShutdown |

The cart and order requests send the `X-User-ID` header. To place an order, create a user and a product, add the product to that user's cart, then send the order with the same user id.

### Known issues

- "Create User" is set to `GET` in the working copy, so it lists users instead of creating one. Set it back to `POST`.
- Both actuator requests return `404`, because those endpoints aren't exposed ([actuator.md](actuator.md#known-issues)).
- The cart "delete" request uses user `1`, while "add" and the order use user `2`.
- There is no request for `DELETE /api/products/{id}`.

## Approach per layer

**Status: planned. Add a row to the table above for each test class you write.**

| Layer | Test style | Notes |
|---|---|---|
| Controller | `@WebMvcTest(UserController.class)` with `MockMvc`, with the service mocked through `@MockitoBean` | Checks routes, status codes and JSON without starting the full app. In Spring Boot 4 the test-slice annotations live in per-module packages (for example `org.springframework.boot.webmvc.test.autoconfigure`), so let the IDE resolve the imports. |
| Service | Plain JUnit 5 + Mockito (`@ExtendWith(MockitoExtension.class)`), with the repository mocked | Fast, with no Spring context. Good for the mapping, the soft delete, the `active`-flag behaviour, the cart stock check and order totals. |
| Repository | `@DataJpaTest` (from `spring-boot-starter-data-jpa-test`, already in the POM) | Needs a decision on the database: Testcontainers with PostgreSQL matches the real one best. Test only custom queries (`findByActiveTrue`, `searchProducts`, the `CartItemRepository` methods), not the built-in CRUD methods. |
| End-to-end | `@SpringBootTest(webEnvironment = RANDOM_PORT)` with a REST client | Use sparingly. |

## Conventions

- Mirror the main package: tests for `com.app.ecom.service.UserService` go in `src/test/java/com/app/ecom/service/UserServiceTest.java`.
- Name test methods after the behaviour: `fetchUser_returnsEmpty_whenIdUnknown`.
- Any new endpoint should come with at least one controller test for the success path and one for the not-found or invalid path.
