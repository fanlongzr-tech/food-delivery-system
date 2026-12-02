# Part A: Database Design, Normalization, and Query-Bound Indexing

> **Project**: Database Design and Implementation of an Online Food Delivery System (DSC5003 Track 1)  
> **Target DBMS**: MySQL 8.0+ (`InnoDB`, `utf8mb4_unicode_ci`)  
> **Artifacts**:
> - Conceptual ER Diagram (Chen / RG Notation): [`figures/er_conceptual_chen.png`](../figures/er_conceptual_chen.png)
> - Logical & Physical Relational Schema: [`figures/er_logical_schema.png`](../figures/er_logical_schema.png)
> - Mermaid ER Source: [`figures/er_diagram.mmd`](../figures/er_diagram.mmd)
> - DDL & Index Definitions: [`sql/01_schema.sql`](../sql/01_schema.sql)
> - Views & Bound Workload Queries (`Q1`–`Q15`): [`sql/02_views_and_queries.sql`](../sql/02_views_and_queries.sql)
> - Sanity Seed Data: [`sql/03_seed_small.sql`](../sql/03_seed_small.sql)
> - Automated Verification Script: [`scripts/validate_partA.py`](../scripts/validate_partA.py)

---

## 1. Conceptual Design & ER Modeling

Taking *Meituan Waimai* and *HungryPanda* as domain references, the OLTP database supports two primary operational workflows:
1. **Restaurant Management Backend**: Staff management (`employee`), menu categorization (`category`), individual dish and flavor configuration (`dish`, `dish_flavor`), combo/setmeal composition (`setmeal`, `setmeal_dish`), order fulfillment (`orders`, `order_detail`), and daily sales analytics (`daily_sales_summary`).
2. **Customer Ordering Application**: Customer identity (`user`), delivery address management (`address_book`), transient cart operations (`shopping_cart`), transactional checkout with stock deduction (`orders`, `order_detail`, `dish`, `setmeal`), and paginated order history.

### 1.1 Entity Sets, Weak Entities, and Constraints (DSC5003 / RG Ch.2)

Following the Entity-Relationship notation taught in DSC5003 Lecture 1:

- **Strong Entity Sets (6)**:
  1. `Employee` (PK: `id`; alternate keys: `username`, `id_number`)
  2. `Category` (PK: `id`; alternate key: `name`)
  3. `Dish` (PK: `id`; alternate key: `name`)
  4. `Setmeal` (PK: `id`; alternate key: `name`)
  5. `User` (PK: `id`; alternate key: `openid`)
  6. `Orders` (PK: `id`; alternate key: `number`)
- **Weak Entity Sets (4)** — Each depends on an owner entity via a total-participation, 1-to-many identifying relationship (`ON DELETE CASCADE` in SQL):
  1. `Dish_Flavor` (Owner: `Dish`; partial key: `name`, surrogate PK: `id`) — A flavor configuration has no standalone existence if its parent dish is deleted.
  2. `Address_Book` (Owner: `User`; surrogate PK: `id`) — Delivery addresses belong exclusively to one customer account.
  3. `Shopping_Cart` (Owner: `User`; surrogate PK: `id`) — Transient cart rows exist only within a user's active session.
  4. `Order_Detail` (Owner: `Orders`; surrogate PK: `id`) — Line-item records cannot exist outside a parent order.
- **Many-to-Many Relationship Set (1)**:
  - `Setmeal_Dish` links `Setmeal` ($M$) and `Dish` ($N$) with descriptive attributes `copies`, `name`, and `price`, translated into a junction relation with unique key `(setmeal_id, dish_id)` and surrogate PK `id`.

### 1.2 Key & Participation Constraints

| Relationship | Entities & Cardinality | Key Constraint | Participation Constraint |
| :--- | :--- | :--- | :--- |
| `Maintains` | `Employee` (1) : `Category` (N) | At most 1 creator/updater per event | Partial on `Employee` & `Category` (`ON DELETE SET NULL`) |
| `Classifies` | `Category` (1) : `Dish` (N) | Each `Dish` belongs to exactly 1 `Category` | **Total** on `Dish` (`category_id NOT NULL`, `ON DELETE RESTRICT`) |
| `Groups` | `Category` (1) : `Setmeal` (N) | Each `Setmeal` belongs to exactly 1 `Category` | **Total** on `Setmeal` (`category_id NOT NULL`, `ON DELETE RESTRICT`) |
| `Has_Flavor` | `Dish` (1) : `Dish_Flavor` (N) | Each `Dish_Flavor` identifies 1 `Dish` | **Total** on `Dish_Flavor` (identifying, `ON DELETE CASCADE`) |
| `Setmeal_Dish` | `Setmeal` (M) : `Dish` (N) | M:N (`UNIQUE(setmeal_id, dish_id)`) | Partial on both; `Setmeal` usually contains $\ge 1$ dish |
| `Owns_Addr` | `User` (1) : `Address_Book` (N) | Each address belongs to 1 `User` | **Total** on `Address_Book` (`ON DELETE CASCADE`) |
| `Has_Cart` | `User` (1) : `Shopping_Cart` (N) | Each cart row belongs to 1 `User` | **Total** on `Shopping_Cart` (`ON DELETE CASCADE`) |
| `Places` | `User` (1) : `Orders` (N) | Each order placed by 1 `User` | **Total** on `Orders` (`user_id NOT NULL`, `ON DELETE RESTRICT`) |
| `Ships_To` | `Address_Book` (1) : `Orders` (N) | Each order references 1 `Address_Book` | **Total** on `Orders` (`address_book_id NOT NULL`, `ON DELETE RESTRICT`) |
| `Contains` | `Orders` (1) : `Order_Detail` (N) | Each line item belongs to 1 `Orders` | **Total** on both (`Orders` has $\ge 1$ detail; `ON DELETE CASCADE`) |

![Conceptual Chen ER Diagram](../figures/er_conceptual_chen.png)

### 1.3 ER-to-Relational Mapping Decisions

1. **Surrogate `BIGINT AUTO_INCREMENT` Primary Keys**: In MySQL InnoDB, the primary key is the **Clustered B+ Tree Index** (Alternative 1). Using narrow, monotonically increasing 8-byte `BIGINT` surrogate keys ensures sequential leaf-page appends (eliminating page-split fragmentation), keeps every secondary index entry compact (since secondary leaf entries store `<search_key, PK>`), and simplifies foreign-key joins on weak entities (`dish_flavor`, `order_detail`).
2. **Mutually Exclusive Polymorphic Item Reference (`CHECK` Constraint)**: Both `shopping_cart` and `order_detail` reference *either* a `dish` *or* a `setmeal`. Instead of an untyped `(item_type, item_id)` pair—which cannot enforce relational `FOREIGN KEY` constraints—we store nullable `dish_id` and `setmeal_id` columns guarded by `CHECK ((dish_id IS NOT NULL AND setmeal_id IS NULL) OR (dish_id IS NULL AND setmeal_id IS NOT NULL))`.

![Logical and Physical Relational Schema](../figures/er_logical_schema.png)

---

## 2. Relational Schema, Constraints, and Views (`sql/01_schema.sql`, `sql/02_views_and_queries.sql`)

All 11 core OLTP tables plus 1 pre-aggregated OLAP table (`daily_sales_summary`) are implemented in [`sql/01_schema.sql`](../sql/01_schema.sql) for MySQL 8.0 (`InnoDB`, `utf8mb4`).

### 2.1 Core Table Inventory & Integrity Constraints

| # | Table | PK | Candidate Keys (`UNIQUE`) | Foreign Keys & Referential Actions | Domain / Table `CHECK` Constraints |
| :-: | :--- | :--- | :--- | :--- | :--- |
| 1 | `employee` | `id` | `username`, `id_number` | — | `sex IN (1,2)`, `status IN (0,1)` |
| 2 | `category` | `id` | `name` | `create_user`, `update_user` $\to$ `employee(id)` (`SET NULL`) | `type IN (1,2)`, `status IN (0,1)` |
| 3 | `dish` | `id` | `name` | `category_id` $\to$ `category(id)` (`RESTRICT`); `create/update_user` $\to$ `employee(id)` (`SET NULL`) | `price >= 0`, `status IN (0,1)`, **`stock >= 0`** |
| 4 | `dish_flavor` | `id` | `(dish_id, name)` | `dish_id` $\to$ `dish(id)` (`CASCADE`) | — |
| 5 | `setmeal` | `id` | `name` | `category_id` $\to$ `category(id)` (`RESTRICT`); `create/update_user` $\to$ `employee(id)` (`SET NULL`) | `price >= 0`, `status IN (0,1)`, **`stock >= 0`** |
| 6 | `setmeal_dish` | `id` | `(setmeal_id, dish_id)` | `setmeal_id` $\to$ `setmeal(id)` (`CASCADE`); `dish_id` $\to$ `dish(id)` (`RESTRICT`) | `price >= 0`, `copies > 0` |
| 7 | `user` | `id` | `openid` | — | `sex IS NULL OR sex IN (1,2)` |
| 8 | `address_book` | `id` | — | `user_id` $\to$ `user(id)` (`CASCADE`) | `sex IN (1,2)`, `is_default IN (0,1)` |
| 9 | `shopping_cart` | `id` | — | `user_id`, `dish_id`, `setmeal_id` (`CASCADE`) | `number > 0`, `amount >= 0`, **XOR(`dish_id`, `setmeal_id`)** |
| 10 | `orders` | `id` | `number` | `user_id` $\to$ `user(id)` (`RESTRICT`); `address_book_id` $\to$ `address_book(id)` (`RESTRICT`) | `status BETWEEN 1 AND 6`, `pay_method IN (1,2)`, `pay_status IN (0,1,2)`, `amount >= 0` |
| 11 | `order_detail` | `id` | — | `order_id` $\to$ `orders(id)` (`CASCADE`); `dish_id`, `setmeal_id` (`RESTRICT`) | `number > 0`, `amount >= 0`, **XOR(`dish_id`, `setmeal_id`)** |
| 12 | `daily_sales_summary` | `id` | `(summary_date, dish_id)` | `category_id` $\to$ `category(id)` (`RESTRICT`); `dish_id` $\to$ `dish(id)` (`RESTRICT`) | Pre-aggregated OLAP table (Part B Exp. 3) |

> **Concurrency Hook for Part C**: `dish.stock` and `setmeal.stock` include `CHECK (stock >= 0)` so that even under high-concurrency checkout, database integrity acts as a final safety net alongside `REPEATABLE READ` / `SELECT ... FOR UPDATE` or atomic conditional updates (`WHERE stock >= ?`).

### 2.2 External Schema Views (`sql/02_views_and_queries.sql`)

To provide logical data independence and encapsulate frequent joins for application roles:
1. `v_active_menu`: Projects on-sale dishes joined with active dish categories (`dish.status = 1 AND category.status = 1 AND category.type = 1`).
2. `v_order_summary`: Exposes operational order headers joined with customer nickname for kitchen/dispatch dashboards without exposing sensitive `user.openid` or `id_number`.
3. `v_daily_sales_live`: Computes live daily per-dish order count, units sold, and revenue across `orders ⋈ order_detail ⋈ dish` (`orders.status = 5`), serving as the exact semantic baseline against `daily_sales_summary` in Part B.

---

## 3. Formal BCNF Analysis & Controlled Denormalization Rationale

Following DSC5003 Lecture 6 (*Design Theory*, RG Ch. 19):
- **1NF**: Every column holds an atomic scalar value (`dish_flavor.value` stores serialized option strings treated as an atomic presentation payload).
- **2NF**: No non-prime attribute is partially functionally dependent on any candidate key.
- **BCNF**: A relation $R$ is in **Boyce-Codd Normal Form** if and only if for every non-trivial functional dependency $X \to A$ that holds on $R$, $X$ is a **superkey** of $R$ (equivalently, $\forall X \subseteq R$, either $X^+ = X$ or $X^+ = R$).

### 3.1 Per-Table Functional Dependency & BCNF Proof

All closures below were programmatically verified by [`scripts/validate_partA.py`](../scripts/validate_partA.py):

| Table | Candidate Keys | Non-Trivial Functional Dependencies $F$ | Closure Check | BCNF Status |
| :--- | :--- | :--- | :--- | :--- |
| `employee` | `{id}`, `{username}`, `{id_number}` | `id -> U`, `username -> U`, `id_number -> U` | Every LHS closure $= U$ | **BCNF** |
| `category` | `{id}`, `{name}` | `id -> U`, `name -> U` | Every LHS closure $= U$ | **BCNF** |
| `dish` | `{id}`, `{name}` | `id -> U`, `name -> U` | Every LHS closure $= U$ | **BCNF** |
| `dish_flavor` | `{id}`, `{dish_id, name}` | `id -> {dish_id, name, value}`, `{dish_id, name} -> {id, value}` | Every LHS closure $= U$ | **BCNF** |
| `setmeal` | `{id}`, `{name}` | `id -> U`, `name -> U` | Every LHS closure $= U$ | **BCNF** |
| `user` | `{id}`, `{openid}` | `id -> U`, `openid -> U` | Every LHS closure $= U$ | **BCNF** |
| `orders` | `{id}`, `{number}` | `id -> U`, `number -> U` *(snapshot semantics at checkout)* | Every LHS closure $= U$ under snapshot semantics; see §3.3 for derived/copied redundancy | **BCNF (snapshot)** / Denormalized vs. catalog |
| `order_detail` | `{id}` | `id -> U` *(immutable historical snapshot at order time)* | `{id}^+ = U$ | **BCNF (snapshot)** / Denormalized vs. catalog |
| `address_book` | `{id}` | `id -> U`, **`province_code -> province_name`**, **`city_code -> {city_name, province_code}`**, **`district_code -> {district_name, city_code}`** | `{district_code}^+ \neq U$ (6/14 attrs) | **1NF/2NF (Violates 3NF & BCNF)** |
| `setmeal_dish` | `{id}`, `{setmeal_id, dish_id}` | `id -> U`, `{setmeal_id, dish_id} -> U`, **`dish_id -> {name, price}`** | `{dish_id}^+ = {dish_id, name, price} \neq U$ | **2NF (Violates BCNF)** |
| `shopping_cart` | `{id}` | `id -> U`, **`dish_id -> {name, image, amount}`**, **`setmeal_id -> {name, image, amount}`** | `{dish_id}^+ = {dish_id, name, image, amount} \neq U$ | **2NF (Violates BCNF)** |
| `daily_sales_summary` | `{id}`, `{summary_date, dish_id}` | `id -> U`, `{summary_date, dish_id} -> U`, **`dish_id -> {category_id, dish_name}`** | `{dish_id}^+ = {dish_id, category_id, dish_name} \neq U$ | **2NF (OLAP Pre-Agg)** |

### 3.2 Lossless BCNF Decomposition Proof (Example: `address_book`)

To illustrate the `BCNFDecomp(R)` algorithm on `address_book` ($U$, 14 attributes):
1. Identify the bad FD $X \to Y$: `district_code -> district_name, city_code`. Here $X^+ = \{\text{district\_code}, \text{district\_name}, \text{city\_code}, \text{city\_name}, \text{province\_code}, \text{province\_name}\} \neq U$.
2. Decompose $R$ into:
   - $R_1 = X^+ = (\underline{\text{district\_code}}, \text{district\_name}, \text{city\_code}, \text{city\_name}, \text{province\_code}, \text{province\_name})$
   - $R_2 = (U - X^+) \cup \{\text{district\_code}\} = (\underline{\text{id}}, \text{user\_id}, \text{consignee}, \text{sex}, \text{phone}, \text{district\_code}, \text{detail}, \text{label}, \text{is\_default})$
   - **Lossless Join**: Since $R_1 \cap R_2 = \{\text{district\_code}\}$ and $\text{district\_code} \to R_1$, the decomposition is guaranteed lossless ($R = R_1 \bowtie R_2$).
3. Recursively decompose $R_1$ along `city_code -> city_name, province_code` and `province_code -> province_name` into four BCNF relations: `Province`, `City`, `District`, and `Address_Book_Core`.

### 3.3 Five Controlled Denormalization Reasons (Engineering Trade-offs)

Rather than blindly normalizing all 12 tables into 15+ fragmented tables, we intentionally preserve **five controlled denormalizations** to optimize high-frequency read paths and guarantee historical audit correctness:

1. **Historical Snapshot Immutability (`order_detail.name/image/amount` & `orders.phone/address/user_name/consignee`)**:
   - *Reason*: A dish's catalog `price` or `name` (or a customer's `address_book.detail`) changes over time. If `order_detail` omitted `amount` and relied on `JOIN dish`, repricing "Kung Pao Chicken" from ¥38 to ¥42 would retroactively falsify every historical receipt and financial ledger! Storing snapshots preserves point-in-time truth *and* eliminates multi-table JOINs when customers browse past orders.
2. **Derived Total Caching (`orders.amount`)**:
   - *Reason*: Strictly speaking, `orders.amount` equals $\text{pack\_amount} + \sum (\text{order\_detail.number} \times \text{order\_detail.amount})$. Caching `amount` in `orders` eliminates a `GROUP BY` scan over `order_detail` whenever the customer order list (`Q10`) or lifetime spend (`Q12`) is queried.
   - *Mitigation*: Written atomically inside the checkout ACID transaction.
3. **Administrative Hierarchy Flattening (`address_book.province/city/district_name`)**:
   - *Reason*: Decomposing into `Province ⋈ City ⋈ District` adds 3 foreign-key JOINs to every address-list and checkout screen for static regional strings that almost never rename. Flattening keeps address retrieval a single-table index lookup (`Q8`).
4. **Catalog Read-Path Acceleration (`setmeal_dish.name/price`, `shopping_cart.name/image/amount`)**:
   - *Reason*: Mobile cart badges and combo previews are the highest-QPS read endpoints. Caching display attributes avoids joining `dish` and `setmeal` on every cart drawer open (`Q9`). Update anomalies are controlled by cascading price/name sync inside the admin `UPDATE dish` service or resetting stale cart entries at checkout.
5. **OLAP Pre-Aggregation (`daily_sales_summary`)**:
   - *Reason*: Live merchant sales dashboards (`Q15a`) require a 3-way join (`orders ⋈ order_detail ⋈ dish`) with range filtering and `GROUP BY`, scaling linearly ($O(N)$) with order volume. Pre-aggregating daily totals by `(summary_date, dish_id)` violates BCNF (`dish_id -> category_id, dish_name`) but turns dashboard queries (`Q15b`) into bounded $O(\log M + k)$ index range scans (empirically benchmarked in Part B Experiment 3).

---

## 4. Query-Bound Index Inventory (DSC5003 Ch.8–9)

In InnoDB, every table's `PRIMARY KEY (id)` is a **Clustered B+ Tree Index (Alternative 1)** where leaf pages store the full data records. All secondary indexes listed below are **Unclustered B+ Tree Indexes (Alternative 2)** storing `<search_key, pk_id>`.

### 4.1 Index-to-Query Binding Matrix

| Index Name | Table & Key Columns | Type | Bound Query | Access Plan, Leftmost Prefix & Trade-off Rationale |
| :--- | :--- | :--- | :--- | :--- |
| `uk_employee_username` | `employee (username)` | Unique | Login Auth | $O(\log N)$ equality lookup at staff login; enforces unique login ID. |
| `uk_employee_id_number` | `employee (id_number)` | Unique | HR Check | Prevents duplicate national ID registration. |
| `uk_category_name` | `category (name)` | Unique | Admin CRUD | Enforces unique category labels; supports exact name lookup. |
| `idx_category_type_status_sort` | `category (type, status, sort)` | Composite | **Q1** | Filters `type=1 AND status=1` via leading equality prefixes and streams rows in `sort ASC` order **without `filesort`**. |
| `uk_dish_name` | `dish (name)` | Unique | **Q3** | Supports exact match and right-open prefix search (`LIKE 'Kung Pao%'`) via B+ tree range scan. |
| `idx_dish_cat_status_sort` | `dish (category_id, status, sort)` | Composite | **Q2** | Customer menu hot-path: equality on `(category_id, status)` + pre-sorted `sort ASC` leaf scan (zero `filesort`). |
| `uk_dish_flavor_dish_name` | `dish_flavor (dish_id, name)` | Unique | **Q4** | Enforces one entry per `(dish_id, name)` AND serves `WHERE dish_id = ?` via **leftmost prefix**—deliberately avoiding a redundant single-column `(dish_id)` index. |
| `idx_setmeal_cat_status` | `setmeal (category_id, status)` | Composite | **Q5** | Speeds up active combo retrieval per category. |
| `uk_setmeal_dish_pair` | `setmeal_dish (setmeal_id, dish_id)` | Unique | Combo Detail | Prevents duplicate dishes in a combo and serves `WHERE setmeal_id = ?` via leftmost prefix. |
| `idx_setmeal_dish_dish` | `setmeal_dish (dish_id, setmeal_id)` | Composite | **Q6** | Reverse-lookup index: checks which active setmeals depend on a `dish_id` before taking a dish off-sale (Covering for `setmeal_id`). |
| `uk_user_openid` | `user (openid)` | Unique | OAuth Login | $O(\log N)$ single-row lookup during WeChat/OAuth authentication. |
| `idx_user_phone` | `user (phone)` | Secondary | **Q7** | Enables customer support lookup by phone without full table scan. |
| `idx_address_user_default` | `address_book (user_id, is_default)` | Composite | **Q8** | Fetches a user's default address (`user_id = ? AND is_default = 1`) in a single B+ tree probe. |
| `idx_cart_user_dish_setmeal` | `shopping_cart (user_id, dish_id, setmeal_id)` | Composite | **Q9** | Accelerates both "load user cart" (`user_id = ?`) and "check item exists" (`user_id, dish_id, setmeal_id`). |
| `uk_orders_number` | `orders (number)` | Unique | Order Lookup | Direct lookup by business order number (receipt/support). |
| `idx_orders_user_time_id` | `orders (user_id, order_time DESC, id DESC)` | Composite | **Q10a / Q10b** | **Part B Exp. 1 & 2**: Eliminates `filesort` on `ORDER BY order_time DESC, id DESC` and supports $O(\log N)$ **Keyset Pagination** (`(order_time, id) < (?, ?)`). |
| `idx_orders_status_time` | `orders (status, order_time, id)` | Composite | **Q11 / Q15a** | Serves merchant live order-board (`status = 2`) and date-windowed completed order scans (`status = 5 AND order_time BETWEEN ...`). |
| `idx_orders_user_status_amt` | `orders (user_id, status, amount)` | **Covering** | **Q12** | **Index-Only Plan**: Answers `COUNT(*), SUM(amount)` directly from secondary index leaf pages (`Using index`) without random clustered-page lookups. |
| `idx_order_detail_order` | `order_detail (order_id, dish_id)` | Composite | **Q13 / Q15a** | Fetches line items for an order (`order_id = ?`) and accelerates `orders ⋈ order_detail` nested-loop joins. |
| `idx_order_detail_dish_cov` | `order_detail (dish_id, order_id, number, amount)` | **Covering** | **Q14** | **Index-Only Plan**: Computes per-dish total units & revenue (`SUM(number), SUM(number*amount)`) purely from secondary index leaf entries. |
| `idx_order_detail_setmeal` | `order_detail (setmeal_id)` | Secondary | FK / Analytics | Supports FK enforcement (`ON DELETE RESTRICT`) and combo sales analysis. |
| `uk_daily_sales_date_dish` | `daily_sales_summary (summary_date, dish_id)` | Unique | ETL Upsert | Enables idempotent `ON DUPLICATE KEY UPDATE` summary refreshes. |
| `idx_daily_sales_date_cat_rev` | `daily_sales_summary (summary_date, category_id, total_revenue)` | Composite | **Q15b** | **Part B Exp. 3**: Accelerates date-range + category revenue rollups over the pre-aggregated summary table. |

### 4.2 Write-Amplification & Maintenance Trade-offs

Per DSC5003 Lecture 9, secondary indexes accelerate reads (`SELECT`) at the cost of extra B+ tree maintenance on `INSERT`/`UPDATE`/`DELETE` and additional buffer pool / disk space:
- **`orders` (4 indexes: PK + 1 Unique + 3 Composite)** and **`order_detail` (4 indexes: PK + 3 Secondary)**: These are the highest-write tables (up to 500k rows in Part B). We avoid indexing low-selectivity standalone columns (like `pay_method`, `delivery_status`, or `tableware_status`) and carefully pack high-value queries (`Q10a/b`, `Q11`, `Q12`, `Q15a`) into 3 non-redundant composite indexes.
- **Zero-Redundancy Leftmost-Prefix Pruning**: We deliberately omitted standalone indexes on `dish_flavor(dish_id)` (covered by `uk_dish_flavor_dish_name`), `setmeal_dish(setmeal_id)` (covered by `uk_setmeal_dish_pair`), and `shopping_cart(user_id)` (covered by `idx_cart_user_dish_setmeal`).

---

## 5. Verification Summary & Handoff to Parts B and C

1. **Automated Validation**: Executing `python scripts/validate_partA.py` verified:
   - Exact BCNF / controlled-denormalization closure proofs across all 12 tables.
   - Successful execution of all DDL constraints (`CHECK (stock >= 0)`, `CHECK (XOR)`), 3 views (`v_active_menu`, `v_order_summary`, `v_daily_sales_live`), and all 15 bound queries (`Q1`–`Q15b`), including numerical parity between `Q15a` (Live JOIN) and `Q15b` (Pre-aggregated summary).
2. **Handoff to Part B (Data & Experiments)**:
   - Scale data generator targets `orders` and `order_detail` across $1\text{k} \to 10\text{k} \to 100\text{k} \to 500\text{k}$ rows.
   - Experiment 1 toggles `idx_orders_user_time_id` / `idx_orders_status_time`; Experiment 2 benchmarks `Q10a` (`OFFSET`) vs. `Q10b` (Keyset); Experiment 3 benchmarks `Q15a` (3-table `JOIN`) vs. `Q15b` (`daily_sales_summary`).
3. **Handoff to Part C (Implementation & Concurrency)**:
   - `dish.stock` and `setmeal.stock` (guarded by `CHECK (stock >= 0)`) are built into [`sql/01_schema.sql`](../sql/01_schema.sql) for concurrent order-checkout isolation experiments.
