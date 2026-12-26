# Databases

Each service has its own database, and **no service reads another's tables**. To use another service's data, call its API.

| Database | Owner | Tables |
|---|---|---|
| `userdb` | user-service | `user_table`, `addresses` |
| `product` | product-service | `products` |
| `order` | order-service | `cart_item`, `orders`, `order_item` |

All three run in **one** Postgres 14 container with one login, to keep local setup light. The separation is by convention: nothing technically stops a service from connecting to another's database.

`order` is an SQL keyword, so it needs quotes in SQL: `CREATE DATABASE "order"`.

## user-service

| Table | Fields |
|---|---|
| `user_table` | id, first name, last name, email, phone, role, `address_id` → `addresses`, created/updated times |
| `addresses` | id, street, city, state, country, zipcode |

`role` is `CUSTOMER` (the default) or `ADMIN`, stored as a number.

## product-service

| Table | Fields |
|---|---|
| `products` | id, name, description, price, stock quantity, category, image URL, active, created/updated times |

`active = false` marks a soft-deleted product.

## order-service

| Table | Fields |
|---|---|
| `cart_item` | id, `user_id`, `product_id`, quantity, price, created/updated times |
| `orders` | id, `user_id`, total amount, status, created/updated times |
| `order_item` | id, `product_id`, quantity, price, `order_id` → `orders` |

- `price` is the **line total** (unit price × quantity) in both `cart_item` and `order_item`.
- `status` is one of `PENDING`, `CONFIRMED`, `SHIPPED`, `DELIVERED`, `CANCELLED`. New orders are `CONFIRMED`; nothing changes it yet.

## No foreign keys across services

In the monolith, `cart_item.user_id` was a foreign key, so the database refused unknown users. Now the user is in a different database, so `user_id` and `product_id` are plain numbers:

- order-service checks them over HTTP before saving ([communication.md](communication.md)).
- If the user or product later changes or disappears, the order database isn't told.

Links **inside** a service, such as `order_item` → `orders`, are still real foreign keys.

## How they're created

- **Databases:** `init-db/create-databases.sql` runs the first time Postgres starts with an empty volume ([docker.md](docker.md#databases-on-first-start)).
- **Tables:** Hibernate creates and updates them at startup (`ddl-auto: update`). There are no migration scripts.

## Looking at the data

Open pgAdmin at `http://localhost:5050` and add a server with host `postgres`, port `5432`, and the username and password from `docker-compose.yml`. Or use the command line:

```bash
docker exec -it postgres_container psql -U embarkx -d order -c "select * from cart_item"
```
