# Running Locally with Docker

One command builds and starts everything. You only need Docker; Java and Maven run inside the containers.

```bash
docker compose up --build -d
docker compose ps
```

The first build is slow because each service downloads its own Maven dependencies.

## Containers

| Compose service | Built from | Port |
|---|---|---|
| `postgres` | `postgres:14` | 5432 |
| `user-service` | `./user/user` | 8082 |
| `product-service` | `./product/product` | 8081 |
| `order-service` | `./order/order` | 8083 |
| `pgadmin` | `dpage/pgadmin4` | 5050 |

They share one network, defined in `docker-compose.yml` as `postgres`.

## The Dockerfile

All three services use the same two-stage file:

1. **Build:** a JDK image runs `mvnw clean package -DskipTests`. Tests are skipped because they need a database, which isn't available during a build.
2. **Run:** a smaller JRE image gets only the finished jar.

`.dockerignore` keeps `target` and `.idea` out of the build.

## Addresses inside Docker

**Inside a container, `localhost` means that container.** Containers reach each other by Compose service name:

| From | To Postgres | To user-service |
|---|---|---|
| Your computer (IDE, Postman) | `localhost:5432` | `localhost:8082` |
| Another container | `postgres:5432` | `user-service:8082` |

`application.yml` keeps the `localhost` addresses for running from the IDE. Compose overrides them with environment variables:

| Variable | Overrides | Used by |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `spring.datasource.url` | all three |
| `SERVICES_USER_URL` | `services.user.url` | order-service |
| `SERVICES_PRODUCT_URL` | `services.product.url` | order-service |

A misspelled variable name isn't an error: Spring ignores it and falls back to `localhost`, which then fails to connect.

In `"8081:8081"`, the first port is on your computer and the second is in the container. Services use the second one to reach each other.

## Start order

Postgres has a health check, and the services wait for it to pass (`condition: service_healthy`). order-service also waits for the other two containers to **start**, but not until they're ready, so its calls can fail for the first few seconds.

## Databases on first start

`init-db/create-databases.sql` creates `userdb`, `product` and `order`. Postgres runs it **only when its volume is empty**. If your volume was created without these databases, create them by hand:

```bash
docker exec postgres_container createdb -U embarkx userdb
docker exec postgres_container createdb -U embarkx product
docker exec postgres_container createdb -U embarkx order
```

## Commands

| Command | What it does |
|---|---|
| `docker compose up --build -d` | Start, rebuilding after code changes |
| `docker compose up --build -d order-service` | Rebuild one service |
| `docker compose ps` | Show status |
| `docker compose logs -f order-service` | Follow one service's log |
| `docker compose down` | Stop and keep the data |
| `docker compose down -v` | Stop and **delete all databases** |

## Running a service from the IDE

Start only the infrastructure, then run the services from the IDE or with Maven:

```bash
docker compose up -d postgres pgadmin
cd user/user && ./mvnw spring-boot:run
```

A service can't run in the IDE and in Docker at the same time, because both use the same port.

## Troubleshooting

| Symptom | Likely cause |
|---|---|
| `port is already allocated` or similar | The service is still running in the IDE |
| Container keeps showing `Restarting` | Read `docker compose logs <service>`; often a wrong database URL or variable name |
| `UnknownHostException` in the log | Misspelled Compose service name in a URL |
| `Connection refused` to `localhost:5432` | `SPRING_DATASOURCE_URL` isn't set or is misspelled |
| `database "userdb" does not exist` | The volume already existed, so the init script didn't run (see above) |
| Code changes don't show up | Missing `--build` |

## Before using this beyond your own machine

The database password is in the repository, the Postgres and pgAdmin ports are open, and the APIs have no authentication. That's acceptable for local learning only.
