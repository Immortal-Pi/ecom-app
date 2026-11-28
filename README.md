# ecom-application

An e-commerce backend built with Spring Boot. It exposes REST APIs for managing **users** (with addresses) and **products**, stored through Spring Data JPA in an in-memory H2 database.

## Tech stack

Java 27 · Spring Boot 4.1.2 (Spring MVC, Spring Data JPA) · H2 · Lombok · Maven (wrapper). Details: [docs/configuration.md](docs/configuration.md).

## Quick start

```bash
./mvnw spring-boot:run      # starts on http://localhost:8080
./mvnw test                 # runs tests
./mvnw clean package        # builds the jar
```
(On PowerShell, use `.\mvnw.cmd`.)

While the app is running, the H2 console is at `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:test`). Data resets on restart. A Postman collection is in `postman/collections/ecom-monolith/`.

## Layers at a glance

| Layer | Handles | Status | Details |
|---|---|---|---|
| **Controller** | HTTP: URL mapping, request/response JSON, status codes. Delegates to services. | current | [docs/controller.md](docs/controller.md) |
| **Service** | Business logic (soft delete, active-only listing) and DTO ↔ entity mapping. Calls repositories. | current | [docs/service.md](docs/service.md) |
| **DTO** | Request/response classes that form the API contract. | current | [docs/dto.md](docs/dto.md) |
| **Model** | JPA entities: `User`, `Address`, `Product`, `UserRole`. | current | [docs/model.md](docs/model.md) |
| **Repository** | Database access through Spring Data JPA (`UserRepository`, `ProductRepository`). | current | [docs/repository.md](docs/repository.md) |

Request flow: `Client → Controller → Service → Repository → Database (H2)`. See [docs/architecture.md](docs/architecture.md).

## API

| Method | Path | Description |
|---|---|---|
| GET | `/api/users` | List all users |
| GET | `/api/users/{id}` | Get one user (404 if missing) |
| POST | `/api/users` | Create a user, optionally with an address |
| PUT | `/api/users/{id}` | Replace a user's details (404 if missing) |
| GET | `/api/products` | List active products |
| GET | `/api/products/{id}` | Get one product (404 if missing) |
| POST | `/api/products` | Create a product (201) |
| PUT | `/api/products/{id}` | Replace a product's details (404 if missing) |
| DELETE | `/api/products/{id}` | Soft-delete a product (204, or 404) |

Examples: [docs/api.md](docs/api.md).

## Documentation

All detailed docs are in [`docs/`](docs/README.md):
[architecture](docs/architecture.md) ·
[controller](docs/controller.md) ·
[service](docs/service.md) ·
[dto](docs/dto.md) ·
[model](docs/model.md) ·
[repository](docs/repository.md) ·
[api](docs/api.md) ·
[configuration](docs/configuration.md) ·
[testing](docs/testing.md)

When you change code, update the matching doc in the same change. The mapping is in [docs/README.md](docs/README.md#which-doc-to-update-when-code-changes).
