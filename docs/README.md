# Documentation Index

Detailed docs for the microservices. For the overview and diagrams, start with the [root README](../README.md).

## Reading order

1. [monolith-to-microservices.md](monolith-to-microservices.md): how the project got here
2. [architecture.md](architecture.md): the services and how a request moves through them
3. [communication.md](communication.md): how services call each other and handle failures
4. [databases.md](databases.md): which service owns which tables
5. [api.md](api.md): every endpoint, with examples
6. [docker.md](docker.md): running everything locally
7. [postman.md](postman.md): testing by hand
8. [known-issues.md](known-issues.md): limits and next steps

## Monolith docs

The original application has its own docs, kept as a snapshot of the code before the split:

- [Monolith overview](../additional/ecom-application/docs/monolith/README.md)
- [History](../additional/ecom-application/docs/monolith/history.md) · [Architecture](../additional/ecom-application/docs/monolith/architecture.md) · [API](../additional/ecom-application/docs/monolith/api.md) · [Service](../additional/ecom-application/docs/monolith/service.md) · [Model](../additional/ecom-application/docs/monolith/model.md)

The layer conventions there (controller, service, DTO, repository) still apply inside each microservice.

## Which doc to update when code changes

| If you change... | Update |
|---|---|
| An endpoint, request/response DTO or status code | [api.md](api.md), plus the API tables in the [root README](../README.md) |
| `UserClient`, `ProductClient`, or any call between services | [communication.md](communication.md), plus the diagrams in the [root README](../README.md) |
| An entity, table or database | [databases.md](databases.md) |
| Business logic, packages, or a new service | [architecture.md](architecture.md), and [CLAUDE.md](../CLAUDE.md) if the overview changes |
| `Dockerfile`, `docker-compose.yml`, `init-db`, ports, `application.yml` | [docker.md](docker.md) |
| The Postman collections | [postman.md](postman.md) |
| Something listed as a known issue | [known-issues.md](known-issues.md) |

Update the docs in the same commit as the code. Use relative links, and base examples on the real source.
