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
| Database | `com.h2database:h2` (runtime scope), in memory |
| H2 console | `spring-boot-h2console` |
| Lombok | `org.projectlombok:lombok` (optional dependency) |
| Tests | `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test` |
| Build | Maven, through the wrapper (pins Maven 3.10.0) |

Spring Boot manages the dependency versions, so don't add `<version>` to them.

## Commands

Use `./mvnw` in Git Bash and `.\mvnw.cmd` in PowerShell.

| Task | Command |
|---|---|
| Build | `./mvnw clean package` |
| Run (port 8080) | `./mvnw spring-boot:run` |
| All tests | `./mvnw test` |
| One test class | `./mvnw test -Dtest=EcomApplicationTests` |
| One test method | `./mvnw test -Dtest=EcomApplicationTests#contextLoads` |

## `application.yaml`

The file is `src/main/resources/application.yaml`. `application.properties` has been removed. The active settings are:

```yaml
spring:
  application:
    name: ecom-application
  h2:
    console:
      enabled: true
  datasource:
    url: jdbc:h2:mem:test
  jpa:
    show-sql: true
    properties:
      hibernate:
        ddl-auto: create

  logging:
    level:
      org.hibernate.orm.jdbc.bind: trace
```

| Property | Effect |
|---|---|
| `spring.application.name` | Application name |
| `spring.h2.console.enabled` | Turns on the H2 web console at `/h2-console` |
| `spring.datasource.url` | In-memory H2 database named `test` |
| `spring.jpa.show-sql` | Logs the SQL that Hibernate generates |

When you add a property, document it in this section.

### Known issues

- **`logging` is nested under `spring:`**, so the property is `spring.logging.level...`, which Spring ignores. Hibernate bind-parameter tracing is therefore **not** active. Move `logging:` to the top level to turn it on.
- **`spring.jpa.properties.hibernate.ddl-auto` isn't a real setting.** It's passed to Hibernate as `hibernate.ddl-auto`, which Hibernate doesn't recognise. The schema is only created because Spring Boot defaults to `create-drop` for embedded databases. Use `spring.jpa.hibernate.ddl-auto: create` (or `create-drop`).
- The file starts with a commented-out block of the old `.properties`-style keys.

## POM notes

- **Lombok annotation processor:** `maven-compiler-plugin` lists Lombok under `annotationProcessorPaths` in both the `default-compile` and `default-testCompile` executions. Add any other processor (MapStruct, `hibernate-jpamodelgen`) to the same lists, or Lombok stops running.
- **Empty `<licenses>`, `<developers>`, `<scm>`, `<name/>`, `<description/>`, `<url/>`:** these are intentional. They stop the project from inheriting those values from the Spring Boot parent (see `HELP.md`). Don't remove them.

## Database & JPA

**Status: current (H2, in memory)**

- The database is an H2 instance held in memory (`jdbc:h2:mem:test`), so **all data is lost when the app stops.**
- Hibernate creates the tables from the entities at startup ([model.md](model.md)).
- **H2 console:** open `http://localhost:8080/h2-console` while the app is running. Use the JDBC URL `jdbc:h2:mem:test`, user `sa`, and an empty password (Spring Boot's defaults).

### Moving to a real database (planned)

Add a driver (scope `runtime`), for example `org.postgresql:postgresql`, and override the datasource:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/ecom
    username: ecom
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
```

- Keep passwords out of the repo. Read them from environment variables (`${DB_PASSWORD}`).
- For production schemas, use a migration tool (Flyway or Liquibase) with `ddl-auto: validate`, and document it here.
- Keep H2 for tests, or for a `dev` profile (`application-dev.yaml`).
