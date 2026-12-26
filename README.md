# E-commerce Microservices

A learning project that takes a Spring Boot **monolith** and splits it into three **microservices**: user, product and order. Each service has its own database, they talk to each other over HTTP, and everything runs locally with one Docker Compose command.

## Architecture

```mermaid
flowchart TB
    client["Postman / HTTP client"]

    subgraph compose["Docker Compose network"]
        user["user-service<br/>port 8082"]
        product["product-service<br/>port 8081"]
        order["order-service<br/>port 8083<br/>(cart + orders)"]

        subgraph pg["postgres container, port 5432"]
            userdb[("userdb<br/>user_table, addresses")]
            productdb[("product<br/>products")]
            orderdb[("order<br/>cart_item, orders, order_item")]
        end

        pgadmin["pgAdmin<br/>port 5050"]
    end

    client -->|"/api/users"| user
    client -->|"/api/products"| product
    client -->|"/api/cart, /api/orders"| order

    order -->|"does the user exist?"| user
    order -->|"read product, reduce or restore stock"| product

    user --> userdb
    product --> productdb
    order --> orderdb
    pgadmin -.->|"browse databases"| pg
```

- **Each service reads and writes only its own database.** The databases share one Postgres container to keep local setup simple.
- **Only order-service calls other services.** User and product don't depend on anyone.
- The order database stores plain `userId` and `productId` numbers, not foreign keys, so order-service checks them over HTTP before saving.

## What happens when an order is placed

```mermaid
sequenceDiagram
    actor C as Client
    participant O as order-service
    participant U as user-service
    participant P as product-service
    participant DB as order database

    C->>O: POST /api/orders (X-User-ID)
    O->>DB: Read the user's cart
    alt Cart is empty
        O-->>C: 400 Bad Request
    end
    O->>U: GET /api/users/{id}
    alt User not found
        U-->>O: 404
        O-->>C: 400 Bad Request
    end
    loop Each cart item
        O->>P: POST /api/products/{id}/reduce-stock
    end
    alt A product doesn't have enough stock
        P-->>O: 409 Conflict
        O->>P: POST restore-stock for items already reduced
        O-->>C: 400 Bad Request, cart unchanged
    else All stock reduced
        O->>DB: Save order and clear cart
        O-->>C: 201 Created
    end
```

More detail: [docs/communication.md](docs/communication.md).

## Quick start

You need Docker. Nothing else has to be installed, because the services are built inside containers.

```bash
docker compose up --build -d   # build and start everything
docker compose ps              # all five containers should be Up
docker compose down            # stop, keeping the data
```

| What | Address |
|---|---|
| product-service | `http://localhost:8081` |
| user-service | `http://localhost:8082` |
| order-service | `http://localhost:8083` |
| pgAdmin | `http://localhost:5050` |
| PostgreSQL | `localhost:5432` |

Ports 8081 to 8083 must be free, so stop any copies running in your IDE. Setup details and troubleshooting: [docs/docker.md](docs/docker.md).

## API requests

### Called by the client

| Service | Method | Path | What it does |
|---|---|---|---|
| user | GET | `/api/users` | List users |
| user | GET | `/api/users/{id}` | Get one user |
| user | POST | `/api/users` | Create a user |
| user | PUT | `/api/users/{id}` | Update a user |
| product | GET | `/api/products` | List active products |
| product | GET | `/api/products/{id}` | Get one product |
| product | GET | `/api/products/search?keyword=` | Search active, in-stock products by name |
| product | POST | `/api/products` | Create a product |
| product | PUT | `/api/products/{id}` | Update a product |
| product | DELETE | `/api/products/{id}` | Soft-delete a product |
| order | POST | `/api/cart` | Add a product to the cart |
| order | GET | `/api/cart` | View the cart |
| order | DELETE | `/api/cart/items/{productId}` | Remove a product from the cart |
| order | POST | `/api/orders` | Place an order from the cart |

Cart and order requests need an `X-User-ID` header. Bodies, status codes and examples: [docs/api.md](docs/api.md).

### Called between services

| When the client calls | order-service calls | Why |
|---|---|---|
| `POST /api/cart` | `GET product-service/api/products/{id}` | Product exists, is active, has enough stock; get its price |
| `POST /api/cart` | `GET user-service/api/users/{id}` | User exists |
| `POST /api/orders` | `GET user-service/api/users/{id}` | User still exists |
| `POST /api/orders` | `POST product-service/api/products/{id}/reduce-stock?quantity=` | Take the stock |
| `POST /api/orders` that fails partway | `POST product-service/api/products/{id}/restore-stock?quantity=` | Put the stock back |

## Tech stack

Java 27 · Spring Boot 4.2.1 (Spring MVC, Spring Data JPA, Validation) · `RestClient` for service calls · PostgreSQL 14 · Docker Compose · Lombok · Maven wrapper · Postman

## Repository layout

```
├── user/user/            user-service
├── product/product/      product-service
├── order/order/          order-service (cart and orders)
├── init-db/              SQL that creates the three databases
├── docker-compose.yml    runs everything
├── docs/                 microservices documentation
├── CLAUDE.md, AGENTS.md  guidance for AI coding tools
└── additional/
    └── ecom-application/ the original monolith, its docs and the Postman collections
```

`additional/ecom-application/ecom-microservices/` holds an **older copy** of the three services, from before they could call each other. Use the top-level folders.

## Documentation

| Read | For |
|---|---|
| [docs/README.md](docs/README.md) | Index of all the docs |
| [From monolith to microservices](docs/monolith-to-microservices.md) | How and why the split was done |
| [Architecture](docs/architecture.md) | Services, layers, packages and request flows |
| [Communication](docs/communication.md) | How the services call each other and handle failures |
| [Databases](docs/databases.md) | Tables owned by each service |
| [API](docs/api.md) | Full endpoint reference |
| [Docker](docs/docker.md) | Running it locally |
| [Postman](docs/postman.md) | Collections and a test walkthrough |
| [Known issues](docs/known-issues.md) | Current limits and next steps |
| [Monolith docs](additional/ecom-application/docs/monolith/README.md) | The original application |
