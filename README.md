# Food Delivery System — DSC5003 Track 1

Online food delivery demo (Meituan Waimai / HungryPanda style) with a customer ordering app and a
merchant back-office. MySQL is the system of record; the backend owns pricing, stock and order
state; the frontend never sends prices.

> **v1.1.0 — M0–M3 complete and verified (2026-12-02).** The customer flow
> login → browse → cart → checkout → pay → merchant accept → deliver → complete works on phone,
> tablet and desktop. M1 adds three stock strategies, isolation switching, a virtual-thread stress
> matrix, keyset pagination, full admin CRUD, address management, Q12/Q14/Q15 + EXPLAIN, SSE, unpaid
> timeout cancellation, deadlock retry and BCrypt upgrade. M2 adds skeleton/empty states, debounced
> search, optimistic updates, a status timeline, ECharts, ESLint/Prettier/Vitest, route-level code
> splitting and system dark mode. M3 adds the five-tier breakpoint system: phone tabs → tablet
> two-column with a cart drawer → desktop three columns, plus the merchant drawer / 64px rail /
> 220px sidebar forms and touch-detail tuning. v1.1.0 added a Meituan-inspired yellow/black theme
> across both apps. **v2.0.0 replaces that theme and drops Element Plus**: a hand-built rice-paper /
> ink / lacquer system, real photography, serif display type and hairline rules, with one shared
> token sheet behind every screen (see §10).

## 1. Architecture

```mermaid
flowchart LR
  subgraph Browser["Browser · responsive"]
    U["Customer SPA<br/>mobile-first"]
    A["Merchant SPA<br/>desktop-first"]
  end
  subgraph BE["backend · Spring Boot 3.5 / Java 21"]
    JWT["JWT interceptor"]
    CTL["Controllers<br/>/api/user/** · /api/admin/**"]
    SVC["Services<br/>order state machine · checkout"]
    STK["StockDeductor<br/>naive · atomic · pessimistic"]
    MAP["MyBatis mappers<br/>Q1–Q15b"]
  end
  DB[("MySQL 8.4<br/>food_delivery_db")]
  U & A -->|"HTTP JSON + Bearer JWT"| JWT --> CTL --> SVC --> STK --> MAP --> DB
```

Design rules used throughout:

1. Every endpoint maps to a named query from the database design (Q1–Q15b). The Part A SQL scripts
   are intentionally not committed to this public repository.
2. Money and stock are calculated on the server; the cart price is display-only.
3. State changes use conditional updates (`WHERE id = ? AND status = ?`) and affected-row counts.
4. Stock deduction is strategy-switchable; the production default is a single atomic statement:
   `UPDATE dish SET stock = stock - ? WHERE id = ? AND stock >= ?`.
5. `CHECK (stock >= 0)` is the last line of defence, not the concurrency control.

## 2. Tech stack

| Layer | Choice |
| :--- | :--- |
| Backend | Java 21, Spring Boot 3.5.16, MyBatis 3.0.5, HikariCP |
| Auth | jjwt 0.12.6 (HS256 JWT); MD5 seed compatibility with transparent BCrypt upgrade |
| API docs | springdoc-openapi 2.8.17 / Swagger UI |
| Concurrency lab | naive / atomic / pessimistic strategies, per-request isolation override, virtual-thread stress profile |
| Realtime | Server-Sent Events (SSE) for the merchant order board |
| Frontend | Vue 3.5, Vite 8, Vue Router 5, Pinia 4, Axios, ECharts 6 — no UI kit, one hand-built token sheet |
| Frontend tooling | ESLint 10 (flat config), Prettier 3, Vitest 5 |
| Database | MySQL 8.4.9, InnoDB, default REPEATABLE READ |
| Build | Maven Wrapper (`backend/mvnw.cmd` / `backend/mvnw`), npm |

## 3. Requirements

- JDK 21 (`JAVA_HOME` set)
- Node.js 22.12+ (tested on 22.23.5; Vite 8 also accepts 20.19+) and npm
- MySQL 8.x listening on `127.0.0.1:3306`
- Windows: use `npm.cmd` (PowerShell execution policy blocks `npm.ps1`)
- Chrome/Edge/Firefox for the UI

## 4. One-click start

> The public repository does not include the Part A SQL scripts. Place them in `sql/` before the
> first run (see §6); otherwise `dbinit` stops with a missing-script error.

### Windows

```bat
start.bat
```

The script checks Java, Node and MySQL, installs frontend dependencies on first run, initializes an
empty database, starts the backend and Vite, waits for both health checks, and opens
<http://localhost:5173>.

```bat
start.bat --prod     :: build the frontend into the backend jar, run one process on :8080
start.bat --reset    :: DROP and re-create the database (asks for Y)
stop.bat             :: stop processes on 8080 and 5173
```

### macOS / Linux

```bash
./start.sh
./start.sh --prod
./start.sh --reset
./stop.sh
```

### Manual start

```bash
# 1. configuration
cp .env.example .env
# edit DB_PASSWORD and JWT_SECRET (32+ chars)

# 2. start MySQL, then initialize an empty database
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dbinit   # 01 -> 03 -> 02

# 3. backend (dev)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# 4. frontend (new terminal)
cd frontend
npm install
npm run dev
```

URLs:

| What | URL |
| :--- | :--- |
| Customer app (dev) | <http://localhost:5173> |
| Merchant console (dev) | <http://localhost:5173/admin/login> |
| Production mode (`--prod`) | <http://localhost:8080> (built SPA + API + Swagger) |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| Health | <http://localhost:8080/actuator/health> |

## 5. Configuration

`.env` is gitignored. `.env.example` documents every key.

| Variable | Default | Notes |
| :--- | :--- | :--- |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `127.0.0.1` / `3306` / `food_delivery_db` | |
| `DB_USER` / `DB_PASSWORD` | `root` / empty | `.env` only; replace the `change-me` placeholder from `.env.example` |
| `DB_POOL_SIZE` | `20` | Hikari maximum pool size; also a stress-matrix independent variable |
| `SERVER_PORT` | `8080` | backend port; Vite proxies `/api` here |
| `JWT_SECRET` | empty | **required**, at least 32 bytes |
| `JWT_TTL_DAYS` | `7` | |
| `CHECKOUT_STRATEGY` | `atomic` | `naive` / `atomic` / `pessimistic`; `naive` requires experiments |
| `CHECKOUT_ISOLATION` | `DEFAULT` | `DEFAULT` / `READ_COMMITTED` / `REPEATABLE_READ` |
| `CHECKOUT_MAX_RETRIES` | `3` | deadlock (1213) / lock wait (1205) retries per checkout |
| `EXPERIMENTS_ENABLED` | `false` | allows `X-Stock-Strategy` / `X-Isolation-Level` headers; dev profile enables it |
| `UNPAID_TIMEOUT_MINUTES` | `15` | scheduled cancellation of stale unpaid orders |
| `STRESS_*` | see `application-stress.yml` | concurrency, stock, dish, strategy, isolation, results dir |
| `MYSQL_HOME` | empty | folder containing `start-mysql.bat` for the one-click script |

## 6. Database lifecycle

The Part A SQL scripts are intentionally **not committed** to this public repository. For local
development, place the three scripts in `sql/` before the first start (the folder is gitignored):

- `01_schema.sql` — creates `food_delivery_db`, 12 tables, indexes and constraints.
- `03_seed_small.sql` — seed data (run **before** `02`).
- `02_views_and_queries.sql` — 3 views, Q1–Q15b, and the `daily_sales_summary` ETL at the end.

Team members can obtain the scripts from Part A. The backend never modifies them. A fresh clone
without `sql/` cannot initialize the database; `dbinit` stops with a clear missing-script error.

`dbinit` runs `01 → 03 → 02` through Spring's `ResourceDatabasePopulator`, so the `mysql` CLI is not
required. Safety rules:

1. `dbinit` refuses a non-empty database unless `--app.dbinit.force=true` is passed. The start
   scripts' `--reset` flag does this after asking for `Y`.
2. `--reset` asks for `Y` before dropping anything.
3. Normal startup checks `information_schema` for all 12 tables and exits with a clear message if the
   database is empty or partially initialized.
4. The start scripts keep a `.db-initialized` marker (gitignored) so ordinary starts never touch data.

## 7. Test accounts

| Role | Credentials |
| :--- | :--- |
| Customer Alice | phone `13800138001` (quick-login button on the login page) |
| Customer Bob | phone `13800138002` |
| Merchant admin | username `admin`, password `123456` |
| Merchant chef | username `wang`, password `123456` |

Customer login is intentionally simulated for development. The production replacement point is the
`UserAuthService.login` lookup: exchange a WeChat code for `openid` and query `uk_user_openid`
instead of accepting a phone number. Seeded employee passwords are MD5; the first successful login
upgrades them to BCrypt, and employees created from the console are written as BCrypt.

## 8. API (v1.1.0)

All responses use `{ "code": 0, "message": "ok", "data": ... }` and carry an `X-Request-Id` header.
Customer endpoints require a `USER` token; merchant endpoints require an `ADMIN` token
(`Authorization: Bearer …`). Login endpoints, Swagger and `/actuator/health` are public.

### Customer

| Method | Path | Query | Notes |
| :--- | :--- | :-: | :--- |
| POST | `/api/user/login` | — | `{ phone }` or `{ userId }` |
| GET | `/api/user/me` | — | profile |
| GET | `/api/user/menu` | view | full active menu grouped by category |
| GET | `/api/user/category` | Q1 | active dish categories |
| GET | `/api/user/dish?categoryId=` | Q2 | on-sale dishes |
| GET | `/api/user/dish/{id}/flavors` | Q4 | flavor dimensions |
| GET | `/api/user/setmeal?categoryId=` | Q5 | on-sale combos |
| GET | `/api/user/setmeal/{id}` | — | combo composition |
| GET | `/api/user/address` | Q8 | address book |
| GET | `/api/user/address/default` | Q8 | default address |
| POST | `/api/user/address` | — | create; the first address becomes default |
| PUT | `/api/user/address/{id}` | — | update fields, optionally set default |
| PUT | `/api/user/address/{id}/default` | — | make it the only default |
| DELETE | `/api/user/address/{id}` | — | delete; a fallback becomes default |
| GET | `/api/user/cart` | Q9 | items + backend totals |
| POST | `/api/user/cart` | Q9 | add item; identical lines merge under a user row lock |
| PUT | `/api/user/cart/{id}` | — | change quantity |
| DELETE | `/api/user/cart/{id}` | — | remove line |
| DELETE | `/api/user/cart` | — | clear cart |
| POST | `/api/user/checkout` | — | strategy-configurable stock deduction; header `Idempotency-Key: <UUID>` |
| GET | `/api/user/orders?page=&size=` | Q10a | OFFSET pagination |
| GET | `/api/user/orders?mode=keyset&cursor=&size=&status=` | Q10b | keyset pagination + optional status filter |
| GET | `/api/user/orders/stats` | Q12 | completed count + lifetime spend (covering index) |
| GET | `/api/user/orders/{id}` | Q13 | receipt with line items |
| POST | `/api/user/orders/{id}/pay` | — | simulated payment, `1 → 2` |
| POST | `/api/user/orders/{id}/cancel` | — | `1/2 → 6`, restores stock once |

### Merchant

| Method | Path | Query | Notes |
| :--- | :--- | :-: | :--- |
| POST | `/api/admin/employee/login` | — | username + password; MD5 seeds upgrade to BCrypt |
| GET | `/api/admin/orders?status=&from=&to=&size=` | Q11 | kitchen board |
| GET | `/api/admin/orders/stream?token=` | — | SSE `orders-changed` events (EventSource token) |
| GET | `/api/admin/orders/{id}` | Q13 | detail + customer snapshot |
| POST | `/api/admin/orders/{id}/accept` | — | `2 → 3` |
| POST | `/api/admin/orders/{id}/reject` | — | `2 → 6` + reason, stock restore, refund |
| POST | `/api/admin/orders/{id}/deliver` | — | `3 → 4` |
| POST | `/api/admin/orders/{id}/complete` | — | `4 → 5` |
| POST | `/api/admin/stats/dashboard` | Q11/Q15b | today orders, revenue, pending queue |
| POST | `/api/admin/sales/refresh` | ETL | `daily_sales_summary` upsert from `02` Part 3 |
| GET | `/api/admin/sales/dish/{dishId}` | Q14 | lifetime units + revenue |
| GET | `/api/admin/sales/daily?source=live\|preagg&from=&to=` | Q15a/b | live JOIN vs pre-aggregated |
| GET | `/api/admin/sales/explain?query=q12\|q14\|q15a\|q15b` | EXPLAIN | query plan rows |
| GET/POST/PUT/DELETE | `/api/admin/categories[/{id}]` | Q1 | category CRUD |
| GET/POST/PUT/DELETE | `/api/admin/dishes[/{id}]` | Q2/Q3 | dish CRUD + prefix search |
| GET | `/api/admin/dishes/{id}/setmeals` | Q6 | active combos referencing a dish |
| GET/POST/PUT/DELETE | `/api/admin/setmeals[/{id}]` | Q5 | setmeal + composition CRUD |
| GET/POST/PUT/DELETE | `/api/admin/employees[/{id}]` | — | employee CRUD, BCrypt passwords |
| GET | `/api/admin/users?phone=` | Q7 | exact phone lookup |

### Error codes

| Code | HTTP | Meaning |
| :-: | :-: | :--- |
| 40000 | 400 | validation / bad request |
| 40100 / 40101 | 401 | not logged in / token expired |
| 40300 | 403 | forbidden / disabled account |
| 40400 | 404 | not found |
| 40900 | 409 | illegal state transition or a record still referenced by other data |
| 40901 | 409 | unique-key conflict / idempotency key used by another customer |
| 42200 | 422 | cart empty |
| 42201 | 422 | insufficient stock; `data.details` lists type, id, name, requested, stock |
| 42202 | 422 | item off sale; `data.details` lists the affected items |
| 50301 | 503 | deadlock / lock wait timeout (retry) |

## 9. Checkout, strategies, isolation and stress

Checkout supports three stock strategies. The strategy and isolation can be fixed in `.env`, or
overridden per request with `X-Stock-Strategy` / `X-Isolation-Level` when `EXPERIMENTS_ENABLED=true`
(the dev profile enables it; production ignores the headers).

| Strategy | SQL behaviour | Role |
| :--- | :--- | :--- |
| `naive` | snapshot `SELECT stock`, then absolute `UPDATE stock = newValue` | intentional lost-update demo; requires experiments |
| `atomic` | `UPDATE … SET stock = stock - n WHERE id = ? AND stock >= n` | production default |
| `pessimistic` | `SELECT … FOR UPDATE`, check, then relative `UPDATE` | teaching / complex rules |

Lines are processed in a deterministic order (user → dish id → setmeal id). `atomic` and
`pessimistic` lock rows in that order; `naive` intentionally skips locking to demonstrate lost
updates. A checkout is one `TransactionTemplate` execution:

1. `SELECT … FROM user WHERE id = ? FOR UPDATE` — serializes checkouts for the same customer.
2. Look up `orders.number` from `Idempotency-Key`; if it already exists for this customer, return the
   first result without deducting stock again.
3. Read the cart and the default/selected address.
4. Re-price every line from the catalog; reject off-sale items with 42202.
5. Deduct every line with the selected strategy; on failure the whole transaction rolls back and the
   API returns 42201 with fresh stock values.
6. Insert `orders` + `order_detail`, clear the cart, return `{ orderId, orderNumber, amount }`.

Deadlocks (MySQL 1213) and lock-wait timeouts (1205) are retried up to `CHECKOUT_MAX_RETRIES` times;
each retry starts from a fully rolled-back transaction. The same key is safe because the number is
derived from the UUID. Unpaid orders older than 15 minutes are cancelled by the scheduler, restoring
stock once via the same conditional-status gate.

### Stress matrix (measured 2026-12-02)

The stress tool is a separate `stress` profile process. It creates N distinct `stress_` customers,
resets stock to S=10, fires N concurrent checkouts with virtual threads, verifies stock/order counts,
writes a per-run CSV, appends to `results/stress_summary.csv`, and cleans up. Full matrix
(S=10, N=20/100/200):

| Strategy | Isolation | N | Success | Failed 422 | Final stock | Sold | Oversold | Invariant | p50 | p95 |
| :--- | :--- | --: | --: | --: | --: | --: | --: | :--- | --: | --: |
| naive | REPEATABLE_READ | 20 | 20 | 0 | 8 | 20 | 10 | false | 141 ms | 168 ms |
| naive | REPEATABLE_READ | 100 | 100 | 0 | 4 | 100 | 90 | false | 304 ms | 449 ms |
| naive | REPEATABLE_READ | 200 | 185 | 15 | 0 | 185 | 175 | false | 520 ms | 797 ms |
| naive | READ_COMMITTED | 20 | 20 | 0 | 8 | 20 | 10 | false | 138 ms | 161 ms |
| naive | READ_COMMITTED | 100 | 100 | 0 | 4 | 100 | 90 | false | 295 ms | 426 ms |
| naive | READ_COMMITTED | 200 | 188 | 12 | 0 | 188 | 178 | false | 406 ms | 663 ms |
| atomic | REPEATABLE_READ | 20 | 10 | 10 | 0 | 10 | 0 | true | 124 ms | 125 ms |
| atomic | REPEATABLE_READ | 100 | 10 | 90 | 0 | 10 | 0 | true | 239 ms | 326 ms |
| atomic | REPEATABLE_READ | 200 | 10 | 190 | 0 | 10 | 0 | true | 467 ms | 536 ms |
| atomic | READ_COMMITTED | 20 | 10 | 10 | 0 | 10 | 0 | true | 120 ms | 127 ms |
| atomic | READ_COMMITTED | 100 | 10 | 90 | 0 | 10 | 0 | true | 267 ms | 323 ms |
| atomic | READ_COMMITTED | 200 | 10 | 190 | 0 | 10 | 0 | true | 532 ms | 596 ms |
| pessimistic | REPEATABLE_READ | 20 | 10 | 10 | 0 | 10 | 0 | true | 129 ms | 139 ms |
| pessimistic | REPEATABLE_READ | 100 | 10 | 90 | 0 | 10 | 0 | true | 233 ms | 296 ms |
| pessimistic | REPEATABLE_READ | 200 | 10 | 190 | 0 | 10 | 0 | true | 369 ms | 432 ms |
| pessimistic | READ_COMMITTED | 20 | 10 | 10 | 0 | 10 | 0 | true | 133 ms | 145 ms |
| pessimistic | READ_COMMITTED | 100 | 10 | 90 | 0 | 10 | 0 | true | 163 ms | 216 ms |
| pessimistic | READ_COMMITTED | 200 | 10 | 190 | 0 | 10 | 0 | true | 564 ms | 625 ms |

Per-request latencies are written to `results/stress_<strategy>_<isolation>_N<n>_<timestamp>.csv`
locally; `results/` is gitignored, so the table above is the public copy of the run.

```bash
# terminal 1: service with experiments enabled (dev profile does this)
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# terminal 2: one stress run
./mvnw spring-boot:run -Dspring-boot.run.profiles=stress \
  -Dspring-boot.run.arguments="--app.stress.concurrency=200 --app.stress.stock=10 \
  --app.stress.strategy=atomic --app.stress.isolation=READ_COMMITTED"
```

On Windows use `mvnw.cmd` and keep the `-Dspring-boot.run.arguments="…"` value quoted. The stress app
does not serve HTTP; it drives the service on `:8080` and exits after the run.

### Concurrency correctness (11.2)

The JUnit integration class `ConcurrencyCorrectnessTest` is disabled by default and uses the real
MySQL database plus stress-only data:

```bash
cd backend
./mvnw.cmd test -Dconcurrency.tests=true -Dtest=ConcurrencyCorrectnessTest
```

It covers: single-item oversell, quantity > 1, multi-item partial shortage rollback, duplicate submit
with the same key, off-sale rejection, accept race, cancel-restores-once, and multi-item deadlock
pressure — each across both isolation levels (and atomic + pessimistic where applicable). **8 tests
passed on 2026-12-02.**

## 10. Frontend

Customer app: login, menu with flavor picker and combo detail, cart, checkout with idempotency key,
order history with keyset infinite scrolling and Q12 stats, receipt with pay/cancel, and a full
address book (create / edit / default / delete). Merchant console: login, dashboard, SSE order board,
sales/EXPLAIN, categories, dishes, setmeals, employees and customer lookup.

| Customer, 1440 | Customer, 390 |
| :--- | :--- |
| ![Customer home at 1440px](docs/screenshots/home-desktop.png) | ![Customer home at 390px](docs/screenshots/home-phone.png) |
| ![Checkout at 1440px](docs/screenshots/checkout-desktop.png) | ![Checkout at 390px](docs/screenshots/checkout-phone.png) |

![Merchant order board](docs/screenshots/console-orders.png)

- Visual system: rice paper `#f4efe4`, ink `#17130e`, lacquer `#a32b22`, a serif display face
  (Songti SC / Noto Serif CJK) over a grotesque body face, 2–6px corners and hairline rules
  instead of shadows. Element Plus is gone; buttons, fields, selects, switches, steppers,
  segmented tabs, tags, tables, modals, drawers and toasts are hand-built on one token sheet
  (`styles/tokens.css` + `styles/base.css`). No dark mode in this release — the palette is the design.
- Photography: eight CC-licensed frames in `public/photos` (siu mei window, roast goose, char siu,
  dai pai dong, four dishes). `utils/photos.js` maps dish names to files, `FoodThumb` falls back to
  a lacquer mark when a name has no photo, and the footer carries a single credit line for the set.

- Axios attaches the bearer token and normalizes errors; 401 clears the session.
- Amounts are rendered from backend values; the only client-side sum is the fixed ¥2.00 packaging fee
  preview at checkout, and the server recalculates the final amount.
- Route-level code splitting: every page is a lazy chunk, so ECharts and the console never enter the
  customer first load. The ECharts chunk is 490 kB (166 kB gzip) and loads only on the two report
  screens.
- Shared `PageSkeleton` / `EmptyState`, debounced dish and phone search, optimistic cart quantity and
  dish on/off-sale toggles with rollback, a five-step receipt timeline, and one toast host plus one
  dialog host (`confirmDialog()` / `promptDialog()`) replacing the old message-box calls.
- Dashboard and Sales use ECharts (tree-shaken `echarts/core`); charts resize with their container
  and read the palette from the CSS tokens.
- The order board uses `EventSource('/api/admin/orders/stream?token=…')`; the backend publishes
  `orders-changed` after checkout, payment, cancellation and merchant transitions. EventSource cannot
  set headers, so the admin JWT is passed as a query parameter on that one endpoint.
- Responsive structure, four breakpoints `1180 / 980 / 860 / 620`:
  - Customer desktop (≥1181): 1200px wrap, 168px category rail + dish rows + 306px sticky docket.
  - Customer laptop (861–1180): 152px rail + dish rows; the docket collapses into the header cart
    drawer.
  - Customer phone/tablet (≤860): photo-first hero, single-column menu without the rail, 3-tab bar
    and a floating total bar that appears only after the hero has scrolled away.
  - Merchant console: 236px numbered rail; off-canvas under 900px behind a hamburger and scrim;
    wide tables scroll inside their frame.
- Touch details: 44px minimum action targets on phones, 16px inputs (prevents iOS zoom), safe-area
  padding on the tab bar, `touch-action: manipulation`, hover lift disabled under `hover: none`.
- LAN device test: `cd frontend && npm.cmd run dev -- --host`, then open
  `http://<PC-LAN-IP>:5173` on the phone. Vite proxies `/api`; MySQL stays on `127.0.0.1`.

Frontend commands:

```bat
cd frontend
npm.cmd run dev          :: Vite on 5173 with /api proxy
npm.cmd run build        :: production bundle in dist/
npm.cmd run lint         :: ESLint flat config
npm.cmd run test         :: Vitest unit tests (format, debounce, breakpoints)
npm.cmd run format       :: Prettier write
```

On macOS/Linux use `npm run <script>` with the same names.

## 11. Verification (actually run on 2026-12-02)

| Check | Result |
| :--- | :--- |
| `mvnw.cmd test` (backend) | passes (JUnit) |
| `npm.cmd run build` (frontend) | succeeds (`dist/`) |
| `dbinit` on non-empty DB | refuses with exit code 2 and a clear message |
| `dbinit` with `--app.dbinit.force=true` | creates 12 tables + 3 views + seed data |
| Login / menu / cart / address | verified through the Vite proxy |
| M0 checkout | stock 120 → 119 and 200 → 198; amount 68.00; cart cleared |
| Same `Idempotency-Key` retry | returns the same order, no second deduction |
| Insufficient stock | 42201 `details: [{type:dish,id:2,name:"Mapo Tofu",requested:2,stock:1}]`, no order persisted, cart retained |
| Off-sale item | 42202 details, no stock change |
| Customer cancel | stock restored, second cancel idempotent |
| Merchant reject | stock restored once, `pay_status = 2` (refunded) |
| BCrypt upgrade | seeded `admin` MD5 re-hashed to `$2a$10$…` on first login |
| Keyset pagination | page 1 + cursor page 2 returned without overlap |
| Q12 / Q14 EXPLAIN | both plans show `Using index` |
| Q6 / Q7 / CRUD | category/dish/setmeal/employee create, update, guards and delete; Q6 combo references; phone lookup |
| Address lifecycle | create, set default, update keeps default, delete restores a fallback default |
| 11.2 concurrency | 8 JUnit scenarios pass (both isolation levels) |
| Stress matrix | 18 runs; atomic/pessimistic invariant true, naive oversold |
| SSE | board updates from checkout/pay events without polling |
| M0–M2 walkthroughs | customer/admin flows, sales EXPLAIN and SSE board at 390px and 1280px; M3 matrix below |
| Frontend lint | `npm.cmd run lint` passes for `src/` and `tests/` |
| Frontend unit tests | `npm.cmd run test`: 16 tests in 3 files (format, debounce, breakpoint boundaries) |
| Frontend build | route chunks emitted per page; ECharts isolated in `SalesBarChart` chunk |
| M2 UI walkthrough | skeleton components wired into every list; debounced search filters without pressing Search; cart stepper updates optimistically; cancelled order shows `el-steps` timeline; empty state rendered for a no-match dish search |
| M2 charts | Dashboard top-dish bar chart and Sales bar chart render from live data |
| M2 dark mode | emulated `prefers-color-scheme: dark`; customer and admin screens switch tokens, chart colours and tables |
| M3 customer matrix | 375, 390, 412, 640, 768, 1024, 1280, 1440 and 1920px: `scrollWidth == innerWidth`, no overflowing blocks |
| M3 customer forms | phone tabs + chips (1→2 columns); tablet 160px sidebar + 2 columns; desktop 200px + 3 columns + 320px cart |
| M3 merchant forms | 390px hidden sidebar + hamburger + banner + dish cards; 768px 64px icon rail; 1024/1366/1920px 220px sidebar |
| M3 interactions | tablet header opens the cart drawer; desktop sidebar collapses to 64px and back |
| M3 touch | 44px buttons/tabs, 16px inputs; landscape 844×390 has no overflow |
| M3 dark | customer and admin at 390/1024px in dark mode, no overflow |
| v1.1.0 UI redesign | Meituan-style yellow/black theme on every customer and merchant page; shop header, category rail/sidebar, floating cart, 3-tab bar and yellow merchant rail; screenshots at 375/390/768/1024/1440px plus dark mode, no overflow |
| v2.0.0 screens | customer and merchant at 1440/1024/768/390px: `scrollWidth == innerWidth`, zero console errors, no Element Plus selectors left in `src/` |
| v2.0.0 motion | nav underline draws, dish thumbs and chapter photos zoom 1.03–1.035, buttons step 1px, no scroll-triggered fade-ins or parallax |
| v2.0.0 mobile | floating total bar appears only after the hero; category chips wrap at 44px; checkout bar clears the tab bar; credits line clears both |
| v2.0.0 fixes | rail re-syncs above the menu; category anchors land 94px from the top; confirm dialog paints above the drawer; `1 set` / `1 line` plurals |

## 12. Repository layout

```text
food-delivery-system/
├── README.md, start.bat, start.sh, stop.bat, stop.sh, .env.example
├── .gitignore, .gitattributes
├── backend/                     # Spring Boot + MyBatis
│   ├── pom.xml, mvnw, mvnw.cmd, .mvn/
│   └── src/main/java/com/dsc5003/fooddelivery/
│       ├── config/  common/  auth/  checkout/  stress/
│       ├── controller/user/  controller/admin/
│       ├── service/  mapper/  model/
│   └── src/main/resources/application*.yml
├── frontend/                    # Vue 3 + Vite
│   ├── eslint.config.js, .prettierrc.json, vitest.config.js
│   ├── tests/                   # Vitest unit tests
│   └── src/{api,components,composables,layouts,router,stores,styles,utils,views}
├── sql/                         # local-only Part A scripts (gitignored, not in public repo)
├── docs/                        # Part C design + report section 4 draft (Part A SQL is local-only)
└── results/ (local CSVs), data/ # generated outputs, gitignored
```

## 13. Scope: M0–M3 complete

Done in M0:

- Backend skeleton, uniform result/error envelope, request id, JWT for customer and employee.
- Q1, Q2, Q4, Q5, Q8 (read), Q9, Q10a, Q11, Q13 endpoints; menu view; atomic checkout with user
  lock and idempotency key; pay/cancel/reject/accept/deliver/complete; dashboard; ETL refresh.
- Customer and merchant UI; one-click start; database guard and safe dbinit; Swagger; Git repository.

Done in M1:

- naive / atomic / pessimistic strategies, per-request isolation override, deadlock retry, stress
  profile + 18-run matrix, 11.2 correctness JUnit suite.
- Keyset pagination + infinite scroll; Q12, Q14, Q15a/b and EXPLAIN; Q3 search, Q6 checks, Q7 lookup.
- Full address management; category/dish/setmeal/employee CRUD; BCrypt upgrade; SSE order board;
  unpaid timeout cancellation.

Done in M2:

- Shared skeleton screens and empty states across customer and merchant lists; error toasts already
  normalised by the Axios layer.
- Debounced dish/customer search; optimistic cart quantities, removal and dish on/off-sale toggles
  with rollback; cancel/reject reason prompts; `el-steps` order timeline; lazy images in `FoodThumb`.
- ECharts top-dish charts on Dashboard and Sales (tree-shaken, lazy chunk).
- ESLint 10 flat config, Prettier, Vitest suite; route-level code splitting; system dark mode.

Done in M3:

- Five-tier `useViewport` (xs/sm/md/lg/xl) and structural switches; customer three-form layout with
  category sidebars and a reusable cart panel/drawer; merchant drawer, 64px rail and collapsible
  220px sidebar; phone card lists for orders, dishes and customers.
- Touch targets, iOS input zoom prevention, safe-area padding and `hover: none` behaviour.
- Device-matrix verification from 375px to 1920px plus landscape rotation, with zero horizontal
  overflow and zero console errors.

UI pass (v1.1.0):

- Meituan-inspired yellow/black visual system across all customer and merchant pages, including the
  shop header, category rail/sidebar, floating cart, 3-tab bar, status pills and dark-mode palette.
  No API or schema changes.

Frontend rewrite (v2.0.0):

- Element Plus, `unplugin-auto-import` and `unplugin-vue-components` removed; the UI is built from
  one token sheet (`styles/tokens.css`), a base layer (`styles/base.css`) and two page layers
  (`storefront.css`, `console.css`), with `ToastHost`, `DialogHost`, `AppModal`, `AppDrawer`,
  `AppSwitch`, `QtyStepper` and `FoodThumb` as the shared primitives.
- Rice paper, ink and lacquer palette; Songti/Noto Serif display type; square 2–6px corners;
  hairline rules; no shadows, no dark mode. Eight CC-licensed photographs in `public/photos` with a
  single credit line in the footer; dish photos resolve by name with a lacquer fallback.
- Every route and API contract kept: same `/api/user/**` and `/api/admin/**` calls, keyset paging,
  idempotency key, SSE order stream, 42201/42202/40901 handling and EXPLAIN columns.
- Fixed on the way: the category rail now re-syncs when scrolling back above the menu, category
  anchors land below the sticky header, `1 sets` / `1 items` plurals, the confirm dialog now sits
  above the order drawer, and the mobile checkout bar no longer covers the primary action.

Not implemented (optional): setmeal linkage deduction and the deliberate deadlock demo from M1, plus
vue-i18n and a manual dark-mode switch from M2.

## 14. Troubleshooting

| Symptom | Fix |
| :--- | :--- |
| First Maven build is slow | the project uses the Aliyun mirror via `.mvn/settings.xml`; retry if the network is unstable |
| `npm` blocked by execution policy | use `npm.cmd` (start.bat does) |
| `ERROR 2003` / cannot connect | start MySQL (`MYSQL_HOME\start-mysql.bat`) and wait 2–3 s |
| 8080 or 5173 in use | run `stop.bat` / `stop.sh`, or change `SERVER_PORT` |
| `Access denied` | check `DB_USER` / `DB_PASSWORD` in `.env` |
| Empty menu | run `dbinit` and make sure `03_seed_small.sql` ran |
| `01_schema.sql not found` during `dbinit` | copy the three Part A scripts into `sql/` (see §6); they are not in the public clone |
| “database is not empty, refusing to initialize” | protection: use `start.bat --reset` only when the data can be discarded |
| “partially initialized, missing tables” | reset after confirming, or ask Part A to restore the schema manually |
| `Duplicate entry` during init | ran `03` twice; reset from `01` |
| Vite fails while optimizing dependencies | remove/rename `frontend/node_modules/.vite` and restart; common on restricted filesystems, not an app error |
| Checkout returns 42201 | the response `data.details` names the dish/combo, requested quantity and remaining stock |
| Order board does not update | confirm the page shows “Live updates (SSE)”; check the admin JWT query token and that Vite is proxying `/api` |
| Stress run returns 401/40000 | start the service with the `dev` profile (experiments enabled); `naive` requires `EXPERIMENTS_ENABLED=true` |
| Cannot delete a dish/setmeal | orders or combos reference it (Q6/delete guard); take it off sale instead |
