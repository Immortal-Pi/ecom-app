# Testing

The tests that exist today and how each layer should be tested.

## Current tests

**Status: current**

| Test | What it checks |
|---|---|
| `src/test/java/com/app/ecom/EcomApplicationTests.java` → `contextLoads` | `@SpringBootTest`: the whole Spring context starts, including JPA against the in-memory H2 database |

Commands are in [configuration.md](configuration.md#commands) (`./mvnw test`, `-Dtest=Class#method`).

## Manual testing with Postman

**Status: current**

A Postman collection, `ecom-monolith`, is checked in under `postman/collections/ecom-monolith/`, with a `users/` folder (create, get, update) and a `products/` folder (create, update, delete, examples). `.postman/resources.yaml` links it to a Postman workspace. All the requests target `http://localhost:8080`, so start the app first (`./mvnw spring-boot:run`). If you add or change an endpoint, update the matching request.

## Approach per layer

**Status: planned. Add a row to the table above for each test class you write.**

| Layer | Test style | Notes |
|---|---|---|
| Controller | `@WebMvcTest(UserController.class)` with `MockMvc`, with the service mocked through `@MockitoBean` | Checks routes, status codes and JSON without starting the full app. In Spring Boot 4 the test-slice annotations live in per-module packages (for example `org.springframework.boot.webmvc.test.autoconfigure`), so let the IDE resolve the imports. |
| Service | Plain JUnit 5 + Mockito (`@ExtendWith(MockitoExtension.class)`), with the repository mocked | Fast, with no Spring context. Good for the mapping, the soft delete, and the `active`-flag behaviour. |
| Repository | `@DataJpaTest` (from `spring-boot-starter-data-jpa-test`, already in the POM) | Runs against embedded H2. Test only custom or derived queries (`findByActiveTrue`), not the built-in CRUD methods. |
| End-to-end | `@SpringBootTest(webEnvironment = RANDOM_PORT)` with a REST client | Use sparingly. |

## Conventions

- Mirror the main package: tests for `com.app.ecom.service.UserService` go in `src/test/java/com/app/ecom/service/UserServiceTest.java`.
- Name test methods after the behaviour: `fetchUser_returnsEmpty_whenIdUnknown`.
- Any new endpoint should come with at least one controller test for the success path and one for the not-found or invalid path.
