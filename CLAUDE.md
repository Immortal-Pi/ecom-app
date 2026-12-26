# CLAUDE.md

Guidance for Claude Code and other AI coding tools working in this repository.

## What this is

A learning project: an e-commerce monolith split into three Spring Boot microservices. Overview and diagrams: [README.md](README.md). Detailed docs: [docs/README.md](docs/README.md).

## Where the code is

| Path | What | Port | Database |
|---|---|---|---|
| `user/user` | user-service | 8082 | `userdb` |
| `product/product` | product-service | 8081 | `product` |
| `order/order` | order-service: cart and orders | 8083 | `order` |
| `additional/ecom-application` | The original monolith, for reference | 8080 | `ecomdb` |

**Don't edit `additional/ecom-application/ecom-microservices/`.** It's an older copy of the three services. Searches will match both copies, so check the path.

## Stack

Java 27, Spring Boot 4.2.1, Spring Data JPA, PostgreSQL 14, `RestClient`, Lombok, Maven wrapper, Docker Compose.

## Commands

From the repository root:

- Start everything: `docker compose up --build -d`
- Rebuild one service: `docker compose up --build -d order-service`
- Logs: `docker compose logs -f order-service`
- Stop, keeping data: `docker compose down` (adding `-v` **deletes the databases**)

From a service folder such as `user/user` (`./mvnw` in Bash, `.\mvnw.cmd` in PowerShell):

- Run: `./mvnw spring-boot:run`
- Compile: `./mvnw compile`
- Test: `./mvnw test` (needs Postgres: `docker compose up -d postgres`)

There's no parent POM, so each service is built separately.

## Architecture rules

- A service uses only its own database. For anything else, call the owning service's API.
- Only order-service calls others, through `UserClient` and `ProductClient` in its `client` package.
- References to other services are plain IDs (`Long userId`), never JPA relations.
- Clients turn an expected 404 or 409 into a normal result. Other failures must propagate, so nothing is saved when a check couldn't be made.
- Stock changes go through product-service's atomic `reduce-stock` and `restore-stock`. Don't read, check and save.
- `@Transactional` doesn't cover other services. If `createOrder` changes something remotely, it needs an undo.
- `price` in `CartItem` and `OrderItem` is the **line total**, not the unit price. Don't multiply it by quantity again.
- Service URLs are configuration (`services.user.url`), overridden by environment variables in `docker-compose.yml`.
- Layers are controller → service → repository. Controllers use DTOs and don't call repositories.
- Entities are named with `@Entity(name = "products")`, so JPQL must use `products`, not `Product`.

Details: [architecture](docs/architecture.md), [communication](docs/communication.md), [databases](docs/databases.md), [API](docs/api.md), [Docker](docs/docker.md), [Postman](docs/postman.md).

## Before changing code

Check [docs/known-issues.md](docs/known-issues.md), since what looks like a bug may already be listed.

## Keep the docs in step

Update the matching doc in the same change as the code. The mapping is in [docs/README.md](docs/README.md#which-doc-to-update-when-code-changes). The monolith docs in `additional/ecom-application/docs/monolith/` are a frozen snapshot; don't update them for microservice changes.

<!-- postman-note-start -->
## Postman

This repository keeps its API work as Postman files under `postman/`: specs, collections, environments, flows and mocks, beside the code, reviewable in Git and runnable in CI. Build on them instead of ad-hoc requests or one-off scripts, so tests, mocks and docs stay reusable and nobody redoes the work next session.

For API work, look at the project first, then load the `postman:` skill that fits before writing code. `postman:api-engineer` is the entry point when no narrower one fits. Pure questions and one-line edits don't need one. If another workflow skill (planning, TDD, debugging) also applies, load it first, then the Postman skill.
<!-- postman-note-end -->
