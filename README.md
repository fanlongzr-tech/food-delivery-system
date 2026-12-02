# Food Delivery System — DSC5003 Track 1

Online food delivery demo (Meituan Waimai / HungryPanda style) with a customer ordering app and a
merchant back-office. MySQL is the system of record; the backend owns pricing, stock and order
state; the frontend never sends prices.

> **Status: M0 complete and verified (2026-12-02).** The customer flow
> login → browse → cart → checkout → pay → merchant accept → deliver → complete works on phone and
> desktop viewports. M1 (three stock strategies, stress matrix, keyset pagination, CRUD, EXPLAIN
> panel) is **not** implemented yet.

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
    STK["StockDeductor<br/>atomic UPDATE (M0)"]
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
4. Stock is deducted with a single atomic statement:
   `UPDATE dish SET stock = stock - ? WHERE id = ? AND stock >= ?`.
5. `CHECK (stock >= 0)` is the last line of defence, not the concurrency control.

## 2. Tech stack

| Layer | Choice |
| :--- | :--- |
| Backend | Java 21, Spring Boot 3.5.16, MyBatis 3.0.5, HikariCP |
| Auth | jjwt 0.12.6 (HS256 JWT), MD5 compatibility for seeded employee passwords (M0) |
| API docs | springdoc-openapi 2.8.17 / Swagger UI |
| Frontend | Vue 3.5, Vite 8, Vue Router 5, Pinia 4, Element Plus 2.14, Axios |
| Database | MySQL 8.4.9, InnoDB, default REPEATABLE READ |
| Build | Maven Wrapper (`backend/mvnw.cmd` / `backend/mvnw`), npm |

## 3. Requirements

- JDK 21 (`JAVA_HOME` set)
- Node.js 22+ and npm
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
| Customer app | <http://localhost:5173> |
| Merchant console | <http://localhost:5173/admin/login> |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| Health | <http://localhost:8080/actuator/health> |

## 5. Configuration

`.env` is gitignored. `.env.example` documents every key.

| Variable | Default | Notes |
| :--- | :--- | :--- |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `127.0.0.1` / `3306` / `food_delivery_db` | |
| `DB_USER` / `DB_PASSWORD` | `root` / empty | password only in `.env` |
| `DB_POOL_SIZE` | `20` | Hikari maximum pool size (future stress variable) |
| `SERVER_PORT` | `8080` | backend port; Vite proxies `/api` here |
| `JWT_SECRET` | empty | **required**, at least 32 bytes |
| `JWT_TTL_DAYS` | `7` | |
| `CHECKOUT_STRATEGY` | `atomic` | M0 accepts `atomic` only |
| `CHECKOUT_ISOLATION` | `DEFAULT` | `DEFAULT` / `READ_COMMITTED` / `REPEATABLE_READ` |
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

1. `dbinit` refuses a non-empty database unless `--reset` is passed.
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
instead of accepting a phone number. Employee passwords remain MD5-compatible with the seed data in
M0; M1 upgrades them to BCrypt transparently after login.

## 8. API (M0)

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
| GET | `/api/user/cart` | Q9 | items + backend totals |
| POST | `/api/user/cart` | Q9 | add item; identical lines merge under a user row lock |
| PUT | `/api/user/cart/{id}` | — | change quantity |
| DELETE | `/api/user/cart/{id}` | — | remove line |
| DELETE | `/api/user/cart` | — | clear cart |
| POST | `/api/user/checkout` | — | atomic stock deduction; header `Idempotency-Key: <UUID>` |
| GET | `/api/user/orders?page=&size=` | Q10a | OFFSET pagination (M0) |
| GET | `/api/user/orders/{id}` | Q13 | receipt with line items |
| POST | `/api/user/orders/{id}/pay` | — | simulated payment, `1 → 2` |
| POST | `/api/user/orders/{id}/cancel` | — | `1/2 → 6`, restores stock once |

### Merchant

| Method | Path | Query | Notes |
| :--- | :--- | :-: | :--- |
| POST | `/api/admin/employee/login` | — | username + password |
| GET | `/api/admin/orders?status=&from=&to=&size=` | Q11 | kitchen board |
| GET | `/api/admin/orders/{id}` | Q13 | detail + customer snapshot |
| POST | `/api/admin/orders/{id}/accept` | — | `2 → 3` |
| POST | `/api/admin/orders/{id}/reject` | — | `2 → 6` + reason, stock restore, refund |
| POST | `/api/admin/orders/{id}/deliver` | — | `3 → 4` |
| POST | `/api/admin/orders/{id}/complete` | — | `4 → 5` |
| POST | `/api/admin/stats/dashboard` | Q11/Q15b | today orders, revenue, pending queue |
| POST | `/api/admin/sales/refresh` | ETL | `daily_sales_summary` upsert from `02` Part 3 |

### Error codes

| Code | HTTP | Meaning |
| :-: | :-: | :--- |
| 40000 | 400 | validation / bad request |
| 40100 / 40101 | 401 | not logged in / token expired |
| 40300 | 403 | forbidden / disabled account |
| 40400 | 404 | not found |
| 40900 | 409 | illegal state transition; response has `data.details.currentStatus` |
| 40901 | 409 | unique-key conflict / idempotency key used by another customer |
| 42200 | 422 | cart empty |
| 42201 | 422 | insufficient stock; `data.details` lists type, id, name, requested, stock |
| 42202 | 422 | item off sale; `data.details` lists the affected items |
| 50301 | 503 | deadlock / lock wait timeout (retry) |

## 9. Checkout, idempotency and stock

M0 uses the **atomic** strategy: one conditional `UPDATE` per line inside a transaction, with rows
locked in a deterministic order (user → dish id asc → setmeal id asc). A checkout is one
`TransactionTemplate` execution:

1. `SELECT … FROM user WHERE id = ? FOR UPDATE` — serializes checkouts for the same customer.
2. Look up `orders.number` from `Idempotency-Key`; if it already exists for this customer, return the
   first result without deducting stock again.
3. Read the cart and the default/selected address.
4. Re-price every line from the catalog; reject off-sale items with 42202.
5. Deduct every line atomically; on failure the whole transaction rolls back and the API returns 42201
   with fresh stock values.
6. Insert `orders` + `order_detail`, clear the cart, return `{ orderId, orderNumber, amount }`.

The order number is `ORD` + the UUID without hyphens (35 chars). A retry with the same key after a
timeout returns the same order. Cancellations and rejections flip `status` conditionally, so stock is
restored exactly once.

`CHECKOUT_STRATEGY=atomic` is enforced at startup in M0. The `naive` / `pessimistic` strategies, the
stress profile and the comparison matrix are M1 work.

## 10. Frontend

Customer app: login, menu with flavor picker and combo detail, cart, checkout with idempotency key,
order list and receipt with pay/cancel. Merchant console: login, dashboard, order board with 5-second
polling and accept/reject/deliver/complete actions.

- Axios attaches the bearer token and normalizes errors; 401 clears the session.
- Amounts are rendered from backend values; the only client-side sum is the fixed ¥2.00 packaging fee
  preview at checkout, and the server recalculates the final amount.
- Element Plus components are imported on demand by `unplugin-vue-components`; the full Element Plus
  stylesheet is imported once. (M2 adds route-level code splitting and drops the large single chunk.)
- Basic responsive behaviour: customer bottom tabs on small screens, desktop header above 900px;
  merchant board switches from a table to cards below 900px.

## 11. Verification (actually run on 2026-12-02)

| Check | Result |
| :--- | :--- |
| `backend/mvnw.cmd test` | passes (JUnit) |
| `frontend/npm.cmd run build` | succeeds (`dist/`) |
| `dbinit` on non-empty DB | refuses with exit code 2 and a clear message |
| `dbinit --force` | creates 12 tables + 3 views + seed data |
| Login / menu / cart / address | verified through the Vite proxy |
| Checkout | stock 120 → 119 and 200 → 198; amount 68.00; cart cleared |
| Same `Idempotency-Key` retry | returns the same order, no second deduction |
| Insufficient stock | 42201 `details: [{type:dish,id:2,name:"Mapo Tofu",requested:2,stock:1}]`, no order persisted, cart retained |
| Off-sale item | 42202 details, no stock change |
| Customer cancel | stock restored, second cancel idempotent |
| Merchant reject | stock restored once, `pay_status = 2` (refunded) |
| Browser walkthrough | login → add dish (flavor Mild) → cart → checkout → pay → admin accept/deliver/complete → Completed receipt, at 390px and 1280px |

The stress matrix, keyset pagination and EXPLAIN panel are **not** run because they belong to M1.

## 12. Repository layout

```text
food-delivery-system/
├── README.md, start.bat, start.sh, stop.bat, stop.sh, .env.example
├── .gitignore, .gitattributes
├── backend/                     # Spring Boot + MyBatis
│   ├── pom.xml, mvnw, mvnw.cmd, .mvn/
│   └── src/main/java/com/dsc5003/fooddelivery/
│       ├── config/  common/  auth/  checkout/
│       ├── controller/user/  controller/admin/
│       ├── service/  mapper/  model/
│   └── src/main/resources/application*.yml
├── frontend/                    # Vue 3 + Vite
│   └── src/{api,components,composables,layouts,router,stores,styles,utils,views}
├── sql/                         # local-only Part A scripts (gitignored, not in public repo)
├── docs/                        # Part A/C/D documents
└── results/, data/              # Part B outputs (gitignored)
```

## 13. M0 scope and M1 backlog

Done in M0:

- Backend skeleton, uniform result/error envelope, request id, JWT for customer and employee.
- Q1, Q2, Q4, Q5, Q8 (read), Q9, Q10a, Q11, Q13 endpoints; menu view; atomic checkout with user
  lock and idempotency key; pay/cancel/reject/accept/deliver/complete; dashboard; ETL refresh.
- Customer and merchant UI; one-click start; database guard and safe dbinit; Swagger; Git repository.

M1 backlog (per `docs/partC_technical_design.md` §12): naive/pessimistic strategies, isolation switch,
stress profile + matrix, keyset pagination and infinite scrolling, Q15a/b with EXPLAIN panel, full
category/dish/setmeal/employee CRUD, full address management, unpaid timeout cancellation, deadlock
retry, BCrypt upgrade, SSE board, optional setmeal linkage.

## 14. Troubleshooting

| Symptom | Fix |
| :--- | :--- |
| First Maven build is slow | the project uses the Aliyun mirror via `.mvn/settings.xml`; retry if the network is unstable |
| `npm` blocked by execution policy | use `npm.cmd` (start.bat does) |
| `ERROR 2003` / cannot connect | start MySQL (`MYSQL_HOME\start-mysql.bat`) and wait 2–3 s |
| 8080 or 5173 in use | run `stop.bat` / `stop.sh`, or change `SERVER_PORT` |
| `Access denied` | check `DB_USER` / `DB_PASSWORD` in `.env` |
| Empty menu | run `dbinit` and make sure `03_seed_small.sql` ran |
| “database is not empty, refusing to initialize” | protection: use `start.bat --reset` only when the data can be discarded |
| “partially initialized, missing tables” | reset after confirming, or ask Part A to restore the schema manually |
| `Duplicate entry` during init | ran `03` twice; reset from `01` |
| Vite dev server crashes with a bulk-delete guard | remove `frontend/node_modules/.vite` (or rename it) and restart; this is a host sandbox restriction, not an app error |
| Checkout returns 42201 | the response `data.details` names the dish/combo, requested quantity and remaining stock |
