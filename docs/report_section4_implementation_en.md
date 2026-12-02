# 4. System Implementation

> Draft for D (Part C contribution, target ≈ 1.5 pages).
> Items marked **[TBD]** are filled in after the stress-test runs in M1.

## 4.1 Architecture and Query-Bound Design

The application follows a three-tier architecture. A Vue 3 single-page application provides a customer ordering client (mobile-first, responsive) and a restaurant management console (desktop-first). Both call a Spring Boot 3.5 REST API written in Java 21, which connects to the MySQL 8.4 database through HikariCP and MyBatis. All SQL is written explicitly in annotation-based mappers; no ORM-generated SQL is used. This keeps the application consistent with the physical design in Section 3: every endpoint is backed by one of the query-bound statements `Q1`–`Q15b`, so each request exercises exactly the index it was designed for, and the SQL can be compared side by side with the `EXPLAIN` plans reported by Part B.

Three rules govern the service layer. First, prices and stock are computed on the server from catalog values; the client never submits a price, and `order_detail.amount` is stored as an immutable snapshot at checkout time. Second, every order-state transition is a conditional update (`UPDATE orders SET status = ? WHERE id = ? AND status = ?`), which makes transitions idempotent and free of race conditions. Third, stock is only ever modified with relative expressions (`stock = stock ± n`), never by writing back a value read earlier.

The repository is a single Git repository containing `sql/` (Part A scripts, the single source of truth), `backend/`, `frontend/`, `scripts/`, `results/` and `docs/`. A one-command bootstrap (`start.bat` / `start.sh`) checks the JDK and MySQL, applies `01 → 03 → 02` in order through JDBC on an empty database only (an existing database is never touched; resetting it requires an explicit, confirmed `--reset`), installs dependencies, starts both services and opens the browser. A Maven Wrapper is included, so graders only need a JDK. The REST API is documented automatically by springdoc-openapi at `/swagger-ui.html`.

## 4.2 REST API Mapped to the Query-Bound Workload

| Endpoint | Query | Bound index |
| :--- | :-: | :--- |
| `GET /api/user/dish?categoryId=` | Q2 | `idx_dish_cat_status_sort` |
| `GET/POST /api/user/cart` | Q9 | `idx_cart_user_dish_setmeal` |
| `GET /api/user/orders` (offset / keyset) | Q10a / Q10b | `idx_orders_user_time_id` |
| `GET /api/admin/orders?status=` | Q11 | `idx_orders_status_time` |
| `GET /api/user/orders/stats` | Q12 | `idx_orders_user_status_amt` (covering) |
| `GET /api/admin/sales/dish/{id}` | Q14 | `idx_order_detail_dish_cov` (covering) |
| `GET /api/admin/sales/daily?source=live\|preagg` | Q15a / Q15b | `idx_daily_sales_date_cat_rev` |

Each endpoint accepts an `explain=true` flag in developer mode, so the application itself can display the execution plan next to the query result.

## 4.3 Concurrent Stock Deduction and Transaction Isolation

Checkout is the write path that deducts inventory; cancellation and rejection restore it. Placing an order runs in a single transaction. It first locks the customer's `user` row with `SELECT ... FOR UPDATE`, which serializes concurrent checkouts and cart updates from the same customer, and looks the request up by its `Idempotency-Key`; a retry that arrives after the first request has committed gets the first order back instead of placing a second one. The transaction then reads the cart, reads the default address, generates price snapshots, deducts stock for every line, inserts `orders` and `order_detail`, and clears the cart. If any line lacks stock, the whole transaction rolls back.

The naive pattern *read stock, check, write back* is not atomic. Under MySQL's default `REPEATABLE READ`, a plain `SELECT` is a snapshot read, so two concurrent transactions can both read `stock = 10`, both pass the check, and both write `9`: a lost update that silently oversells. `READ COMMITTED` does not help, because the problem is the two-step application logic, not the isolation level. The `CHECK (stock >= 0)` constraint also cannot detect it, since the written value is valid.

We therefore implemented three interchangeable strategies and compared them under concurrent load (stock S = 10, N concurrent single-item orders, each thread issuing one checkout):

| Strategy | SQL | Mechanism |
| :--- | :--- | :--- |
| Naive (baseline) | `SELECT stock` → `UPDATE … SET stock = :read − n` | Snapshot read + stale absolute write |
| Atomic (default) | `UPDATE … SET stock = stock − n WHERE id = ? AND stock >= n` | Single current read; X row lock; `affected rows = 0` means out of stock |
| Pessimistic | `SELECT … FOR UPDATE` → `UPDATE … SET stock = stock − n` | Explicit current read; lock held to commit |

**[TBD: results table — strategy × isolation level × N ∈ {20, 100, 200}: success, rejected, sold, final stock, oversold, invariant S − final = sold, p95 latency]**

Expected behaviour (to be confirmed by the M1 runs): the naive strategy sells more than S units while stock barely decreases and violates the invariant; the atomic and pessimistic strategies sell exactly S units, reject the rest with a clean "insufficient stock" response, and hold the invariant under both isolation levels.

When a cart contains several items, each transaction locks several rows. Acquiring locks in cart order can deadlock (MySQL error 1213). We sort the lines by `(item type, id)` before deduction so that every transaction acquires locks in the same order; the deadlock disappears. Cancellation and merchant rejection restore stock in the same transaction as the state change, guarded by the conditional status update, so stock is returned exactly once.

Correctness is verified independently of the load test. A suite of concurrent scenarios (single-item overselling, quantity greater than one, partial stock shortage across several items, duplicate submission with the same idempotency key, two administrators racing on the same order, repeated cancellation, and mixed-order multi-item carts) runs against the real MySQL server, with all requests released simultaneously by a latch. Each request uses a different customer, so that the per-customer lock cannot hide the stock race. Every scenario asserts the same invariants: initial stock equals final stock plus the quantity sold; the number of successful responses equals the number of persisted orders; failed requests leave no `orders` or `order_detail` rows and do not modify the cart; and stock is never negative. The suite is run under both `REPEATABLE READ` and `READ COMMITTED` and must give identical results, so that correctness is attributable to locking, conditional updates and constraints rather than to the isolation level.

**[TBD: verification table — scenario, initial stock, concurrency, success / failure counts, final stock, invariant held]**

## 4.4 Pagination and Pre-Aggregation

The customer order history exposes two pagination modes on the same endpoint so that Experiment 2 can be reproduced through the application. Offset mode uses `LIMIT … OFFSET …`. Keyset mode uses the cursor `(order_time, id)`, which is required because `order_time` has second precision and many orders share one timestamp; the descending index `idx_orders_user_time_id (user_id, order_time DESC, id DESC)` serves both the filter and the ordering without a filesort. The mobile client uses keyset pagination with infinite scrolling.

Sales statistics can be served either by the live three-table join (Q15a) or by the pre-aggregated `daily_sales_summary` table (Q15b). An idempotent refresh endpoint re-runs the upsert from `02_views_and_queries.sql`, and the management console can show both plans side by side, which makes the join-versus-pre-aggregation trade-off of Experiment 3 visible in the user interface.

---

### Notes for D

- Length: about 900 words plus two tables; trim Section 4.1 if the template runs long.
- Figures to attach (from Part C): architecture diagram, checkout sequence diagram, stress-test results chart, three screenshots of the responsive UI.
- All numbers in 4.3 must come from `results/` after the M1 stress runs (stress-test table) and from the output of the correctness suite in `partC_technical_design.md` §11.2 (verification table); do not fill them in manually, and keep the "to be confirmed" wording until then.
