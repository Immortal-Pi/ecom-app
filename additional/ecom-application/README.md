# ecom-application

An e-commerce backend built with Spring Boot. It exposes REST APIs for **users** (with addresses), **products**, a **cart** and **orders**, stored through Spring Data JPA in PostgreSQL.

This is the original **monolith**, kept for reference. It has since been split into three microservices: see the [main README](../../README.md) and the [microservices docs](../../docs/README.md).

## Tech stack

Java 27 · Spring Boot 4.1.2 (Spring MVC, Spring Data JPA, Validation, Actuator) · PostgreSQL 14 (Docker Compose) · Lombok · Maven (wrapper). Details: [configuration.md](docs/monolith/configuration.md).

## Quick start

Needs Java 27 and Docker.

```bash
docker compose up -d                                        # PostgreSQL and pgAdmin
docker exec postgres_container createdb -U embarkx ecomdb   # first time only

./mvnw spring-boot:run      # starts on http://localhost:8080
./mvnw test                 # runs tests (needs the database)
./mvnw clean package        # builds the jar (runs the tests too)
```
(On PowerShell, use `.\mvnw.cmd`.)

Check that it's up at `http://localhost:8080/actuator/health`. pgAdmin is at `http://localhost:5050`. A Postman collection is in `postman/collections/ecom-monolith/`.

## Layers at a glance

| Layer | Handles | Details |
|---|---|---|
| **Controller** | HTTP: URL mapping, request/response JSON, status codes. Delegates to services. | [controller.md](docs/monolith/controller.md) |
| **Service** | Business logic (soft delete, stock check, placing orders) and DTO ↔ entity mapping. Calls repositories. | [service.md](docs/monolith/service.md) |
| **DTO** | Request/response classes that form the API contract. | [dto.md](docs/monolith/dto.md) |
| **Model** | JPA entities: `User`, `Address`, `Product`, `CartItem`, `Order`, `OrderItem`. | [model.md](docs/monolith/model.md) |
| **Repository** | Database access through Spring Data JPA. | [repository.md](docs/monolith/repository.md) |

Request flow: `Client → Controller → Service → Repository → Database (PostgreSQL)`. See [architecture.md](docs/monolith/architecture.md).

## API

| Method | Path | Description |
|---|---|---|
| GET | `/api/users` | List all users |
| GET | `/api/users/{id}` | Get one user (404 if missing) |
| POST | `/api/users` | Create a user, optionally with an address |
| PUT | `/api/users/{id}` | Replace a user's details (404 if missing) |
| GET | `/api/products` | List active products |
| GET | `/api/products/{id}` | Get one product (404 if missing) |
| GET | `/api/products/search?keyword=` | Search active, in-stock products by name |
| POST | `/api/products` | Create a product (201) |
| PUT | `/api/products/{id}` | Replace a product's details (404 if missing) |
| DELETE | `/api/products/{id}` | Soft-delete a product (204, or 404) |
| POST | `/api/cart` | Add a product to the user's cart (201, or 400) |
| GET | `/api/cart` | List the user's cart (404 if the user is unknown) |
| DELETE | `/api/cart/items/{productId}` | Remove a product from the cart (204, or 404) |
| POST | `/api/orders` | Place an order from the user's cart (201) |

The cart and order endpoints need an `X-User-ID` header. Examples: [api.md](docs/monolith/api.md).

## Documentation

All detailed docs are in [`docs/`](docs/README.md):

- **Monolith (this application):** [overview](docs/monolith/README.md) ·
  [history](docs/monolith/history.md) ·
  [architecture](docs/monolith/architecture.md) ·
  [controller](docs/monolith/controller.md) ·
  [service](docs/monolith/service.md) ·
  [dto](docs/monolith/dto.md) ·
  [validation](docs/monolith/validation.md) ·
  [model](docs/monolith/model.md) ·
  [repository](docs/monolith/repository.md) ·
  [api](docs/monolith/api.md) ·
  [configuration](docs/monolith/configuration.md) ·
  [actuator](docs/monolith/actuator.md) ·
  [testing](docs/monolith/testing.md)
- **Microservices:** [overview](../../README.md) · [docs](../../docs/README.md) · [how the split was done](../../docs/monolith-to-microservices.md)

When you change code, update the matching doc in the same change. The mapping is in [docs/README.md](docs/README.md#which-doc-to-update-when-code-changes).
