# Monolithic Application

Everything in this folder describes the ecom-application **as a monolith**: one Spring Boot application, one deployable, one PostgreSQL database.

**Status: frozen snapshot.** The application has since been split into microservices: see the [main README](../../../../README.md) and [how the split was done](../../../../docs/monolith-to-microservices.md). Last checked against the code on 2026-12-25, at commit `c01585a` plus the uncommitted move to PostgreSQL. See also [which section to update](../README.md#which-section-to-update).

## What it does

| Feature | Endpoints | Main classes |
|---|---|---|
| Users with an address | `/api/users` | `UserController`, `UserService`, `UserRepository` |
| Products: CRUD, soft delete, search | `/api/products` | `ProductController`, `ProductService`, `ProductRepository` |
| Cart per user | `/api/cart` | `CartController`, `CartService`, `CartItemRepository` |
| Orders placed from the cart | `/api/orders` | `OrderController`, `OrderService`, `OrderRepository` |
| Health and bean inspection | `/actuator` | Spring Boot Actuator |

## How the features depend on each other

All features share one database and call each other in-process. These are the links the split into services had to replace:

| From | Depends on | How |
|---|---|---|
| Cart | Users, Products | `CartService` uses `UserRepository` and `ProductRepository`. `cart_item` has foreign keys to `user_table` and `products`. |
| Orders | Cart | `OrderService` calls `CartService.fetchallItems` and `clearCart`. |
| Orders | Users, Products | `OrderService` uses `UserRepository`. `orders` has a foreign key to `user_table`, and `order_item` has one to `products`. |

Users and Products depend on nothing else.

## Documents

| Doc | What it covers |
|---|---|
| [history.md](history.md) | What was built, stage by stage |
| [architecture.md](architecture.md) | Layers, request flow, package layout, rules between layers |
| [controller.md](controller.md) | REST controllers and conventions |
| [service.md](service.md) | Business logic and conventions |
| [dto.md](dto.md) | Request/response DTOs and how they map to entities |
| [validation.md](validation.md) | Bean Validation: what is and isn't checked |
| [model.md](model.md) | JPA entities and enums |
| [repository.md](repository.md) | Data access with Spring Data JPA |
| [api.md](api.md) | HTTP endpoint reference with examples |
| [configuration.md](configuration.md) | Stack, build, `application.yaml`, PostgreSQL, Docker |
| [actuator.md](actuator.md) | Actuator endpoints and settings |
| [testing.md](testing.md) | Current tests, Postman collection, testing approach |
