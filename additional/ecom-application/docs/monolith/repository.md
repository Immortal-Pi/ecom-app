# Repository Layer

**Status: current**

The repository layer is the only layer that talks to the database. It uses **Spring Data JPA**: you declare interfaces, Spring generates the implementations at runtime, and the code works with entities ([model.md](model.md)) instead of SQL.

## Setup

The dependencies and `application.yaml` settings are in [configuration.md](configuration.md#database--jpa).

## Current repositories

| Repository | Entity / id | Custom methods | Used by |
|---|---|---|---|
| `UserRepository` | `User`, `Long` | none | `UserService`, `CartService`, `OrderService` |
| `ProductRepository` | `Product`, `Long` | `findByActiveTrue()`, `searchProducts(String keyword)` | `ProductService`, `CartService` |
| `CartItemRepository` | `CartItem`, `Long` | `findByUserAndProduct`, `findByUser`, `deleteByUserAndProduct`, `deleteByUser` | `CartService` |
| `OrderRepository` | `Order`, `Long` | none | `OrderService` |

All are in `src/main/java/com/app/ecom/repository/`. Built-in methods in use: `findAll`, `findById`, `save`.

### Custom methods

| Method | Kind | Returns |
|---|---|---|
| `List<Product> findByActiveTrue()` | derived | Products that aren't soft-deleted |
| `List<Product> searchProducts(String keyword)` | `@Query` (JPQL) | Active, in-stock products whose name contains the keyword, ignoring case |
| `CartItem findByUserAndProduct(User, Product)` | derived | The user's cart line for a product, or `null` |
| `List<CartItem> findByUser(User)` | derived | The user's whole cart |
| `void deleteByUserAndProduct(User, Product)` | derived | Removes one cart line |
| `void deleteByUser(User)` | derived | Empties the user's cart |

The search query:

```java
@Query("SELECT p FROM products p where p.active = true and p.stockQuantity >0 AND LOWER(p.name) LIKE LOWER (CONCAT('%',:keyword,'%'))")
```

Derived `deleteBy...` methods need a transaction. `CartService` provides it with its class-level `@Transactional`.

### Known issues

- `UserRepository`, `CartItemRepository` and `OrderRepository` have `@Repository`, which a Spring Data interface doesn't need.
- `ProductRepository` imports `ProductResponse` and `Collection`, and `CartItemRepository` imports `Optional`, without using them. Repositories should know nothing about DTOs.
- `findByUserAndProduct` returns `null` when nothing matches. `Optional<CartItem>` would be safer.
- `%` and `_` in a search keyword act as wildcards.

## Conventions

- One repository per aggregate/entity, named `<Entity>Repository`, in the `repository/` package.
- Make it an interface that extends `JpaRepository<Entity, IdType>`. It needs no class or `@Repository` annotation.
- Only services call repositories. Controllers never do.
- Repositories take and return entities, never DTOs.
- Pick query styles in this order:
  1. **Built-in methods** (`findById`, `save`, ...)
  2. **Derived query methods**: Spring builds the query from the method name (e.g. `findByActiveTrue`)
  3. **`@Query` with JPQL**: refers to entity and field names, not tables and columns. The entity names are currently overridden by `@Entity(name = ...)`, see [model.md](model.md#known-issues).
  4. **Native SQL** (`@Query(nativeQuery = true)`): only when JPQL can't express the query, and document why here
- Transactions belong in the service layer (`@Transactional` on service methods), not here.

## Built-in methods from `JpaRepository`

| Method | Purpose | Used now |
|---|---|---|
| `findAll()` | All rows | `UserService.fetchallUsers` |
| `findById(id)` | `Optional<T>` by primary key | all four services |
| `save(entity)` | Insert (no id) or update (has id). Returns the managed entity with its generated id | all four services |
| `saveAll(list)` | Insert or update many | no |
| `existsById(id)` | Existence check | no |
| `deleteById(id)` | Hard delete by primary key | no (products are soft-deleted, cart items use derived deletes) |
| `count()` | Row count | no |
| `findAll(Pageable)` / `findAll(Sort)` | Paging and sorting | no |

## Derived query keywords (cheat sheet)

`findBy`, `existsBy`, `countBy`, `deleteBy`, combined with `And`, `Or`, `Between`, `LessThan`, `GreaterThan`, `Like`, `Containing`, `StartingWith`, `IgnoreCase`, `In`, `IsNull`, `True`, `False`, `OrderBy<Field>Asc|Desc`. Examples: `findByActiveTrue()`, `findByCategoryIgnoreCaseAndActiveTrue(String category)`, `Optional<User> findByEmail(String email)`.

## Adding a repository or query

Add a row to the **Current repositories** table, list any custom method, and update [service.md](service.md) if a service starts using it.
