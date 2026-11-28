# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Stack

Spring Boot 4.1.2 (Spring MVC via `spring-boot-starter-webmvc`), Java 27, Spring Data JPA (Hibernate), H2 in-memory database with the H2 console, Lombok, Maven (wrapper pins Maven 3.10.0). Config is in `src/main/resources/application.yaml` (see [docs/configuration.md](docs/configuration.md#database--jpa)).

## Commands

Use the Maven wrapper (`./mvnw` in Git Bash, `.\mvnw.cmd` in PowerShell):

- Build: `./mvnw clean package`
- Run the app (port 8080 by default): `./mvnw spring-boot:run`
- All tests: `./mvnw test`
- Single test class: `./mvnw test -Dtest=EcomApplicationTests`
- Single test method: `./mvnw test -Dtest=EcomApplicationTests#contextLoads`

There is no linter or formatter configured.

## Architecture

Request flow: `Client → Controller → Service → Repository → Database (H2)`. Classes are split by layer into sub-packages of `com.app.ecom` (`controller`, `service`, `repository`, `models`, `dto`), with `EcomApplication` in the root package as the entry point. Details: [docs/architecture.md](docs/architecture.md).

- **Controllers** (`controller/`: `UserController` on `/api/users`, `ProductController` on `/api/products`): handle HTTP only (routing, request/response JSON, status codes), take and return DTOs, and delegate to services. → [docs/controller.md](docs/controller.md)
- **Services** (`service/`: `UserService`, `ProductService`): hold the business logic (e.g. product soft delete, listing only active products) and map DTOs to entities and back by hand. → [docs/service.md](docs/service.md)
- **DTOs** (`dto/`: `UserRequest`/`UserResponse`, `ProductRequest`/`ProductResponse`, `AddressDTO`): the API's JSON contract. Entities are never exposed. → [docs/dto.md](docs/dto.md)
- **Model** (`models/`): JPA entities `User` (one-to-one `Address`, `UserRole` enum), `Address` and `Product`, with creation/update timestamps. → [docs/model.md](docs/model.md)
- **Repositories** (`repository/`: `UserRepository`, `ProductRepository`): Spring Data `JpaRepository` interfaces. Only services call them. → [docs/repository.md](docs/repository.md)

Endpoint reference: [docs/api.md](docs/api.md). Config and DB setup: [docs/configuration.md](docs/configuration.md). Tests and the Postman collection: [docs/testing.md](docs/testing.md).

## Documentation maintenance (required)

Detailed docs live in `docs/` (index and code→doc mapping: [docs/README.md](docs/README.md)). This file and `README.md` hold only the high-level overview. **Every code change must update the matching docs in the same change**:

- Read the relevant `docs/<layer>.md` for conventions before changing a layer.
- Controller or endpoint change → `docs/controller.md`, `docs/api.md`, and the API table in `README.md`.
- Service change → `docs/service.md`. Model or entity change → `docs/model.md`. Repository or query change → `docs/repository.md`. DTO change → `docs/dto.md` (and the JSON examples in `docs/api.md`).
- New dependency, property or plugin → `docs/configuration.md` (and the Stack line above if it's significant).
- New layer or area (exception handling, security, validation, ...) → create `docs/<area>.md` and link it from `docs/README.md`, `README.md` and the Architecture section above.
- When something marked **Status: planned** is built (e.g. a production database, exception handling), rewrite that section as **current**. Remove fixed items from **Known issues** lists, and add new ones you notice.
- Keep this Architecture section and `README.md` in sync with the actual layers.

## Build notes

- Lombok is wired as an explicit annotation processor in `maven-compiler-plugin` for both `compile` and `testCompile` executions. Keep that config if adding other annotation processors (e.g. MapStruct) — add them to the same `annotationProcessorPaths`.
- The POM contains intentionally empty `<licenses>`, `<developers>`, `<scm>` elements to block inheritance from the Spring Boot parent (see `HELP.md`); don't remove them.
