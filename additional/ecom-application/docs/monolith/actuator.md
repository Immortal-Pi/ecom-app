# Actuator

Monitoring endpoints from `spring-boot-starter-actuator`, under `/actuator`.

**Status: current**

## Reachable endpoints

| Method | Path | Returns |
|---|---|---|
| GET | `/actuator` | Links to the exposed endpoints |
| GET | `/actuator/health` | Overall status, with details for each component (database, disk space, ...) |
| GET | `/actuator/beans` | Every bean in the application context |

## Settings in `application.yaml`

| Property | Value | Effect |
|---|---|---|
| `management.endpoints.web.exposure.include` | `beans, health` | The only endpoints reachable over HTTP |
| `management.endpoint.health.show-details` | `always` | Shows component details to every caller |
| `management.endpoint.shutdown.enabled` | `true` | Allows the shutdown endpoint, but it isn't exposed (see below) |
| `management.info.env.enabled` | `true` | Adds the `info.*` properties to the info endpoint, which isn't exposed either |
| `management.server.shutdown` | `graceful` | None: not a real property (see below) |
| `info.app.name`, `.description`, `.version` | | Content for the info endpoint |

## Known issues

- **`info`, `loggers` and `shutdown` return `404`** because they aren't in `exposure.include`. The two Postman actuator requests (`loggingConfigActuator`, `actuatorShutdown`) therefore fail, and the `info.app.*` values are never shown. To use them, set `include: beans, health, info, loggers, shutdown`.
- `management.endpoint.shutdown.enabled` is deprecated. Use `management.endpoint.shutdown.access: unrestricted`.
- `management.server.shutdown` isn't a Spring Boot property. The real one is `server.shutdown`, which is already `graceful` by default, so the line can be removed.
- There is no authentication. `beans` and the health details are open to anyone who can reach the port. Secure the endpoints before exposing `shutdown` or `loggers` outside local development.
