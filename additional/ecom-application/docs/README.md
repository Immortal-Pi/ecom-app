# Documentation Index

Detailed documentation for the ecom-application. The high-level overview lives in the root [README.md](../README.md) and in [CLAUDE.md](../CLAUDE.md).

The docs are split by architecture, so the record of the monolith survives the move to microservices.

| Section | Status | Where |
|---|---|---|
| **Monolith** | snapshot of this application, before the split | [monolith/](monolith/README.md) |
| **Microservices** | current | [docs at the repository root](../../../docs/README.md) |

## Monolith

One Spring Boot application with one PostgreSQL database. Start at [monolith/README.md](monolith/README.md) for the overview and the list of docs, or [monolith/history.md](monolith/history.md) for what was built and when.

## Microservices

**Status: current.** The application was split into user, product and order services. Start with the [main README](../../../README.md), then [how the split was done](../../../docs/monolith-to-microservices.md).

## Which section to update

- **Microservice changes** update the [root docs](../../../docs/README.md#which-doc-to-update-when-code-changes), not this folder.
- **`docs/monolith/` is a frozen snapshot.** The table below applies only if the monolith's own code is changed.

## Which doc to update when code changes

| If you change... | Update |
|---|---|
| A `@RestController` class, or add/remove/rename an endpoint | [controller.md](monolith/controller.md), [api.md](monolith/api.md), endpoint table in [../README.md](../README.md) |
| A `@Service` class | [service.md](monolith/service.md) |
| A request/response DTO | [dto.md](monolith/dto.md), plus the JSON examples in [api.md](monolith/api.md) |
| Validation constraints or `@Valid` | [validation.md](monolith/validation.md) |
| An `@Entity`, its fields or relationships | [model.md](monolith/model.md) |
| A Spring Data repository interface or custom query | [repository.md](monolith/repository.md) |
| Packages, a new layer, or how layers call each other | [architecture.md](monolith/architecture.md), plus the overview in [../CLAUDE.md](../CLAUDE.md) and [../README.md](../README.md) |
| `pom.xml`, `application.yaml`, profiles, `docker-compose.yml` | [configuration.md](monolith/configuration.md), plus the Stack line in [../CLAUDE.md](../CLAUDE.md) |
| `management.*` or `info.*` settings | [actuator.md](monolith/actuator.md) |
| Tests, test tooling, or the Postman collection | [testing.md](monolith/testing.md) |
| A finished feature or milestone | Add a stage to [history.md](monolith/history.md) |
| Exception handlers, security (new areas) | Create a new `docs/monolith/<area>.md`, then link it in [monolith/README.md](monolith/README.md), [../README.md](../README.md) and [../CLAUDE.md](../CLAUDE.md) |

## How to update the docs

1. Change the code.
2. Find the affected docs in the table above and update them in the same change (same commit or PR).
3. If you built something marked **Status: planned**, rewrite that section as **Status: current** and describe what exists now.
4. If you fixed something listed under **Known issues**, remove it from the list. If you noticed a new one, add it.
5. Base code snippets on the real source. Label any snippet that isn't in the code yet as an example.
6. Use relative links so they work on GitHub and in the IDE.
