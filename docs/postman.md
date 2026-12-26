# Testing with Postman

Postman is how the project has been tested throughout: first the monolith, then each service, then the calls between them.

## Collections

They're stored as files in [`additional/ecom-application/postman/collections/`](../additional/ecom-application/postman/collections):

| Collection | Targets | Folders |
|---|---|---|
| `ecom-monolith` | Port 8080 | users, products, cart, order |
| `ecom-microservice` | Ports 8081 to 8083 | users, products, cart, order |

The `examples` requests aren't meant to be sent. They hold sample users and products to copy from.

The monolith's collection is described in its [testing doc](../additional/ecom-application/docs/monolith/testing.md#manual-testing-with-postman).

## Requests to correct first

Some saved requests in `ecom-microservice` were left on another method or still point to the monolith:

| Request | Saved as | Should be |
|---|---|---|
| users / Create User | `GET :8082/api/users` | `POST` |
| users / get | `:8080/api/users/1` | `:8082/api/users/1` |
| products / Create | `GET :8081/api/products` | `POST` |
| products / search | `:8080/api/products/search` | `:8081/api/products/search` |
| cart / add | `GET :8083/api/cart` | `POST` |
| cart / delete | `:8080/api/cart/items/1` | `:8083/api/cart/items/1` |

Also note:

- The cart requests don't all use the same `X-User-ID`: `add` and `place order` use `2`, `allICartIems` and `delete` use `1`. Use one user throughout.
- There are no saved requests for deleting a product, `reduce-stock` or `restore-stock`.

## Walkthrough: from user to order

Start everything with [Docker](docker.md), then send these in order. Replace the IDs with your own.

| # | Request | Expect |
|---|---|---|
| 1 | `POST :8082/api/users` with a user body | `200` |
| 2 | `GET :8082/api/users` | Your user; note its `id` |
| 3 | `POST :8081/api/products` with `"stockQuantity": 20, "active": true` | `201`; note its `id` |
| 4 | `POST :8083/api/cart`, header `X-User-ID`, body `{"productId": 6, "quantity": 5}` | `201` |
| 5 | The same again with quantity 6 | `201` |
| 6 | `GET :8083/api/cart` | One line, quantity 11, `price` = 11 × unit price |
| 7 | `POST :8083/api/orders` | `201`, `totalAmount` = the cart total |
| 8 | `GET :8083/api/cart` | `[]` |
| 9 | `GET :8081/api/products/6` | Stock is down from 20 to 9 |

Bodies are in [api.md](api.md).

## Checking the failure cases

These prove that the services really check with each other.

| Test | Expect |
|---|---|
| Add to cart with `X-User-ID: 9999` | `400` |
| Add an unknown or soft-deleted product | `400` |
| Add more than the stock, in one or two requests | `400` |
| Place an order with an empty cart | `400` |
| Stop user-service (`docker compose stop user-service`), then add to cart | `500`, nothing saved |
| `reduce-stock?quantity=99999` | `409`, stock unchanged |
| `reduce-stock?quantity=-5` | `409`, stock unchanged |

### The undo test

This checks that stock is put back when an order fails partway:

1. Add product A to the cart, then product B.
2. Set B's `stockQuantity` to `0` with `PUT :8081/api/products/{B}`. Send every field.
3. Place the order: expect `400`.
4. Check that A's stock is **unchanged** and the cart still has both items.
5. Check that `docker compose logs order-service` doesn't say `Could not restore stock`.

The cart isn't read in a guaranteed order. If B happens to be processed first, there's nothing to undo and the test proves less.
