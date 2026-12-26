# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Stack

Spring Boot 4.1.2 (Spring MVC via `spring-boot-starter-webmvc`), Java 27, Spring Data JPA (Hibernate), PostgreSQL 14 via `docker-compose.yml` (with pgAdmin), Bean Validation, Actuator, Lombok, Maven (wrapper pins Maven 3.10.0). Config is in `src/main/resources/application.yaml` (see [docs/monolith/configuration.md](docs/monolith/configuration.md#database--jpa)).

## Commands

The app and the tests need PostgreSQL running with a database named `ecomdb`:

- Start the database: `docker compose up -d`
- Create `ecomdb` (first time only): `docker exec postgres_container createdb -U embarkx ecomdb`

Use the Maven wrapper (`./mvnw` in Git Bash, `.\mvnw.cmd` in PowerShell):

- Build: `./mvnw clean package`
- Run the app (port 8080 by default): `./mvnw spring-boot:run`
- All tests: `./mvnw test`
- Single test class: `./mvnw test -Dtest=EcomApplicationTests`
- Single test method: `./mvnw test -Dtest=EcomApplicationTests#contextLoads`

There is no linter or formatter configured.

## Architecture

This application is the original **monolith**, kept for reference. It has been split into microservices, which live at the repository root: see [../../CLAUDE.md](../../CLAUDE.md) and [../../docs/README.md](../../docs/README.md). The `ecom-microservices/` folder here is an older copy; don't edit it. Overview: [docs/monolith/README.md](docs/monolith/README.md). What was built and when: [docs/monolith/history.md](docs/monolith/history.md).

Request flow: `Client → Controller → Service → Repository → Database (PostgreSQL)`. Classes are split by layer into sub-packages of `com.app.ecom` (`controller`, `service`, `repository`, `models`, `dto`), with `EcomApplication` in the root package as the entry point. Details: [docs/monolith/architecture.md](docs/monolith/architecture.md).

- **Controllers** (`controller/`: `UserController` on `/api/users`, `ProductController` on `/api/products`, `CartController` on `/api/cart`, `OrderController` on `/api/orders`): handle HTTP only (routing, request/response JSON, status codes), take and return DTOs, and delegate to services. Cart and order endpoints identify the user by the `X-User-ID` header. → [docs/monolith/controller.md](docs/monolith/controller.md)
- **Services** (`service/`: `UserService`, `ProductService`, `CartService`, `OrderService`): hold the business logic (e.g. product soft delete, cart stock check, turning a cart into an order) and map DTOs to entities and back by hand. `OrderService` calls `CartService`. → [docs/monolith/service.md](docs/monolith/service.md)
- **DTOs** (`dto/`: `UserRequest`/`UserResponse`, `ProductRequest`/`ProductResponse`, `AddressDTO`, `CartItemRequest`/`CartItemResponse`, `OrderResponse`, `OrderItemDTO`): the API's JSON contract. Don't expose entities (`CartItemResponse` still does; it's a known issue). → [docs/monolith/dto.md](docs/monolith/dto.md)
- **Validation**: Bean Validation constraints on request DTOs with `@Valid` in the controller. Only the cart uses it so far. → [docs/monolith/validation.md](docs/monolith/validation.md)
- **Model** (`models/`): JPA entities `User` (one-to-one `Address`, `UserRole` enum), `Address`, `Product`, `CartItem`, `Order` (one-to-many `OrderItem`, `OrderStatus` enum) and `OrderItem`. → [docs/monolith/model.md](docs/monolith/model.md)
- **Repositories** (`repository/`: `UserRepository`, `ProductRepository`, `CartItemRepository`, `OrderRepository`): Spring Data `JpaRepository` interfaces. Only services call them. → [docs/monolith/repository.md](docs/monolith/repository.md)

Endpoint reference: [docs/monolith/api.md](docs/monolith/api.md). Config and DB setup: [docs/monolith/configuration.md](docs/monolith/configuration.md). Actuator: [docs/monolith/actuator.md](docs/monolith/actuator.md). Tests and the Postman collection: [docs/monolith/testing.md](docs/monolith/testing.md).

## Documentation maintenance (required)

Detailed docs live in `docs/`, split by architecture (index and code→doc mapping: [docs/README.md](docs/README.md)). This file and `README.md` hold only the high-level overview.

- **The split is done**, so `docs/monolith/` is the frozen snapshot of the monolith. Don't update it for microservice changes.
- **Microservice docs** are in [`docs/` at the repository root](../../docs/README.md).
- The rules below apply only if the monolith's own code is changed.

**Every change to the monolith's code must update the matching docs in the same change** (file names below are in `docs/monolith/`):

- Read the relevant `<layer>.md` for conventions before changing a layer.
- Controller or endpoint change → `controller.md`, `api.md`, and the API table in `README.md`.
- Service change → `service.md`. Model or entity change → `model.md`. Repository or query change → `repository.md`. DTO change → `dto.md` (and the JSON examples in `api.md`). Validation change → `validation.md`.
- New dependency, property, plugin or `docker-compose.yml` change → `configuration.md` (and the Stack line above if it's significant). Actuator settings → `actuator.md`.
- Finished feature or milestone → add a stage to `history.md`.
- New layer or area (exception handling, security, ...) → create `<area>.md` and link it from `docs/monolith/README.md`, `README.md` and the Architecture section above.
- When something marked **Status: planned** is built (e.g. database migrations, exception handling), rewrite that section as **current**. Remove fixed items from **Known issues** lists, and add new ones you notice.
- Keep this Architecture section and `README.md` in sync with the actual layers.

## Build notes

- Lombok is wired as an explicit annotation processor in `maven-compiler-plugin` for both `compile` and `testCompile` executions. Keep that config if adding other annotation processors (e.g. MapStruct) — add them to the same `annotationProcessorPaths`.
- The POM contains intentionally empty `<licenses>`, `<developers>`, `<scm>` elements to block inheritance from the Spring Boot parent (see `HELP.md`); don't remove them.
