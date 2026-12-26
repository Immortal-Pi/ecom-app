# Configuration & Build

The stack, build setup, runtime properties and database configuration.

## Stack

**Status: current**

| Component | Version / detail |
|---|---|
| Java | 27 (`<java.version>` in `pom.xml`) |
| Spring Boot | 4.1.2 (`spring-boot-starter-parent`) |
| Web | `spring-boot-starter-webmvc` (Spring MVC, embedded Tomcat, Jackson) |
| Persistence | `spring-boot-starter-data-jpa` (Spring Data JPA, Hibernate) |
| Database | PostgreSQL 14 in Docker, with the `org.postgresql:postgresql` driver (runtime scope) |
| Validation | `spring-boot-starter-validation` ([validation.md](validation.md)) |
| Monitoring | `spring-boot-starter-actuator` ([actuator.md](actuator.md)) |
| Lombok | `org.projectlombok:lombok` (optional dependency) |
| Tests | `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`, `spring-boot-starter-actuator-test` |
| Build | Maven, through the wrapper (pins Maven 3.10.0) |
| Left over | `spring-boot-h2console`, from when the app used H2 (see the known issues) |

Spring Boot manages the dependency versions, so don't add `<version>` to them.

## Commands

Use `./mvnw` in Git Bash and `.\mvnw.cmd` in PowerShell. Running the app, the tests and `package` all need the [database](#database--jpa).

| Task | Command |
|---|---|
| Start the database | `docker compose up -d` |
| Build | `./mvnw clean package` |
| Run (port 8080) | `./mvnw spring-boot:run` |
| All tests | `./mvnw test` |
| One test class | `./mvnw test -Dtest=EcomApplicationTests` |
| One test method | `./mvnw test -Dtest=EcomApplicationTests#contextLoads` |

## `application.yaml`

The file is `src/main/resources/application.yaml`. The active settings, without the Actuator ones (see [actuator.md](actuator.md)):

```yaml
spring:
  application:
    name: ecom-application
  datasource:
    url: jdbc:postgresql://localhost:5432/ecomdb
    username: embarkx
    password: embarkx
  jpa:
    database: POSTGRESQL
    show-sql: true
    hibernate:
      ddl-auto: update
    database-platform: org.hibernate.dialect.PostgreSQLDialect

logging:
  level:
    org.hibernate.orm.jdbc.bind: trace
```

| Property | Effect |
|---|---|
| `spring.application.name` | Application name |
| `spring.datasource.*` | Connection to the `ecomdb` database |
| `spring.jpa.database`, `spring.jpa.database-platform` | Tell Hibernate to use PostgreSQL |
| `spring.jpa.show-sql` | Logs the SQL that Hibernate generates |
| `spring.jpa.hibernate.ddl-auto` | `update`: creates missing tables and columns at startup, and never drops anything |
| `logging.level.org.hibernate.orm.jdbc.bind` | Logs the values bound to SQL parameters |

When you add a property, document it in this section.

### Known issues

- **The database username and password are committed** in `application.yaml` and `docker-compose.yml`. That's tolerable for local development only. Use `${DB_PASSWORD}`-style environment variables for anything else.
- `spring-boot-h2console` is still in `pom.xml`, and it pulls the H2 library in. The console is off, because `spring.h2.console.enabled` is commented out. Remove the dependency if H2 is no longer needed.
- `database-platform` isn't needed: Hibernate detects PostgreSQL and logs a deprecation warning about it.
- Bind-parameter tracing writes personal data (names, emails) to the log. Turn it off outside development.
- The old `.properties`-style keys and the H2 settings are still in the file, commented out.

## POM notes

- **Lombok annotation processor:** `maven-compiler-plugin` lists Lombok under `annotationProcessorPaths` in both the `default-compile` and `default-testCompile` executions. Add any other processor (MapStruct, `hibernate-jpamodelgen`) to the same lists, or Lombok stops running.
- **Empty `<licenses>`, `<developers>`, `<scm>`, `<name/>`, `<description/>`, `<url/>`:** these are intentional. They stop the project from inheriting those values from the Spring Boot parent (see `HELP.md`). Don't remove them.

## Database & JPA

**Status: current (PostgreSQL in Docker)**

`docker-compose.yml` defines two services on a shared `postgres` network, each with its own volume:

| Service | Container | Image | Port | Purpose |
|---|---|---|---|---|
| `postgres` | `postgres_container` | `postgres:14` | 5432 | The database. User and password `embarkx`. |
| `pgadmin` | `pgadmin_container` | `dpage/pgadmin4` | 5050 → 80 | Web UI for the database |

### First-time setup

```bash
docker compose up -d
docker exec postgres_container createdb -U embarkx ecomdb
```

The second command is needed once: Compose doesn't set `POSTGRES_DB`, so only a database named `embarkx` is created, and the app fails to start without `ecomdb`.

Hibernate then creates the tables from the entities when the app starts ([model.md](model.md)). Data is kept in the `postgres` volume and survives restarts of the app and the containers. `docker compose down -v` deletes it.

**pgAdmin:** open `http://localhost:5050` and add a server with host `postgres`, port `5432`, and user and password `embarkx`. The host is the Compose service name because pgAdmin runs in the same network.

### Running the app in a container

There is no Dockerfile and the app isn't in `docker-compose.yml`. An image can be built with Spring Boot's buildpack support and joined to the Compose network. Inside a container `localhost` isn't the database, so override the URL:

```bash
./mvnw spring-boot:build-image -Dspring-boot.build-image.imageName=<name>/ecom-application
docker run -d --name ecom-app -p 8080:8080 \
  --network ecom-application_postgres \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres_container:5432/ecomdb \
  <name>/ecom-application
```

### Before production (planned)

- Read credentials from environment variables.
- Manage the schema with a migration tool (Flyway or Liquibase) and set `ddl-auto: validate`. `update` can't rename or drop columns.
- Set `spring.jpa.open-in-view: false`, after checking that no response relies on lazy loading.
- Use a separate database, or Testcontainers, for tests ([testing.md](testing.md)).
