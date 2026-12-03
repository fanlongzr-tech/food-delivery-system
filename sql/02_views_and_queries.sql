-- ============================================================================
-- DSC5003 Group Project (Track 1)
-- File: sql/02_views_and_queries.sql
-- Description: Views, Query-Bound Workload Statements (Q1-Q15), and EXPLAIN
--              templates matching the Index Inventory in Part A.
-- ============================================================================

USE `food_delivery_db`;

-- ============================================================================
-- PART 1: DATABASE VIEWS (External Schema / Logical Data Independence)
-- ============================================================================

-- V1: Active customer-facing menu combining dish & category
CREATE OR REPLACE VIEW `v_active_menu` AS
SELECT
  d.`id`          AS `dish_id`,
  d.`name`        AS `dish_name`,
  d.`price`,
  d.`stock`,
  d.`image`,
  d.`description`,
  d.`sort`        AS `dish_sort`,
  c.`id`          AS `category_id`,
  c.`name`        AS `category_name`,
  c.`sort`        AS `category_sort`
FROM `dish` d
INNER JOIN `category` c ON d.`category_id` = c.`id`
WHERE d.`status` = 1
  AND c.`status` = 1
  AND c.`type`   = 1;

-- V2: Merchant order fulfillment summary view
CREATE OR REPLACE VIEW `v_order_summary` AS
SELECT
  o.`id`            AS `order_id`,
  o.`number`        AS `order_number`,
  o.`status`,
  o.`pay_status`,
  o.`amount`,
  o.`order_time`,
  o.`estimated_delivery_time`,
  o.`user_id`,
  u.`name`          AS `customer_nickname`,
  o.`consignee`,
  o.`phone`,
  o.`address`
FROM `orders` o
INNER JOIN `user` u ON o.`user_id` = u.`id`;

-- V3: Live daily dish sales aggregation view (baseline for JOIN vs Pre-aggregation)
CREATE OR REPLACE VIEW `v_daily_sales_live` AS
SELECT
  DATE(o.`order_time`)                     AS `summary_date`,
  d.`category_id`,
  d.`id`                                   AS `dish_id`,
  d.`name`                                 AS `dish_name`,
  COUNT(DISTINCT o.`id`)                   AS `total_orders`,
  SUM(od.`number`)                         AS `total_quantity`,
  SUM(od.`number` * od.`amount`)           AS `total_revenue`
FROM `orders` o
INNER JOIN `order_detail` od ON o.`id` = od.`order_id`
INNER JOIN `dish` d          ON od.`dish_id` = d.`id`
WHERE o.`status` = 5
  AND od.`dish_id` IS NOT NULL
GROUP BY DATE(o.`order_time`), d.`category_id`, d.`id`, d.`name`;


-- ============================================================================
-- PART 2: INDEX-BOUND WORKLOAD QUERIES (Q1 - Q15)
-- ============================================================================

-- [Q1] Bound Index: category.idx_category_type_status_sort (type, status, sort)
-- Purpose: Render active dish categories in sidebar in ascending display order.
SELECT `id`, `name`, `sort`
FROM `category`
WHERE `type` = 1 AND `status` = 1
ORDER BY `sort` ASC;

-- [Q2] Bound Index: dish.idx_dish_cat_status_sort (category_id, status, sort)
-- Purpose: Load on-sale dishes for a selected category on the customer menu.
SELECT `id`, `name`, `price`, `stock`, `image`, `description`
FROM `dish`
WHERE `category_id` = 1 AND `status` = 1
ORDER BY `sort` ASC;

-- [Q3] Bound Index: dish.uk_dish_name (name)  [UNIQUE index]
-- Purpose: Prefix/exact dish search in merchant backend or customer search bar.
SELECT `id`, `name`, `category_id`, `price`, `stock`, `status`
FROM `dish`
WHERE `name` LIKE 'Kung Pao%';

-- [Q4] Bound Index: dish_flavor.uk_dish_flavor_dish_name (dish_id, name) [Leftmost prefix]
-- Purpose: Retrieve all flavor dimensions/options when opening a dish card.
SELECT `id`, `name`, `value`
FROM `dish_flavor`
WHERE `dish_id` = 1;

-- [Q5] Bound Index: setmeal.idx_setmeal_cat_status (category_id, status)
-- Purpose: Load active combo/setmeal offerings under a setmeal category.
SELECT `id`, `name`, `price`, `stock`, `image`, `description`
FROM `setmeal`
WHERE `category_id` = 4 AND `status` = 1;

-- [Q6] Bound Index: setmeal_dish.idx_setmeal_dish_dish (dish_id, setmeal_id)
-- Purpose: Before taking a dish off-sale, find all active setmeals referencing it.
SELECT s.`id`, s.`name`, s.`status`
FROM `setmeal_dish` sd
INNER JOIN `setmeal` s ON sd.`setmeal_id` = s.`id`
WHERE sd.`dish_id` = 1 AND s.`status` = 1;

-- [Q7] Bound Index: user.idx_user_phone (phone)
-- Purpose: Customer support lookup by registered phone number.
SELECT `id`, `name`, `phone`, `create_time`
FROM `user`
WHERE `phone` = '13800138001';

-- [Q8] Bound Index: address_book.idx_address_user_default (user_id, is_default)
-- Purpose: Fetch customer's default delivery address during checkout.
SELECT `id`, `consignee`, `phone`, `province_name`, `city_name`, `district_name`, `detail`
FROM `address_book`
WHERE `user_id` = 1 AND `is_default` = 1
LIMIT 1;

-- [Q9] Bound Index: shopping_cart.idx_cart_user_dish_setmeal (user_id, dish_id, setmeal_id)
-- Purpose: Check if a dish already exists in the user's cart before INSERT/UPDATE.
SELECT `id`, `number`, `amount`
FROM `shopping_cart`
WHERE `user_id` = 1 AND `dish_id` = 1 AND `setmeal_id` IS NULL;

-- [Q10a] Bound Index: orders.idx_orders_user_time_id (user_id, order_time DESC, id DESC)
-- Purpose: Customer order history - traditional OFFSET pagination (Experiment 2 baseline).
SELECT `id`, `number`, `status`, `amount`, `order_time`, `consignee`
FROM `orders`
WHERE `user_id` = 1
ORDER BY `order_time` DESC, `id` DESC
LIMIT 20 OFFSET 0;

-- [Q10b] Bound Index: orders.idx_orders_user_time_id (user_id, order_time DESC, id DESC)
-- Purpose: Customer order history - Keyset/Cursor pagination (Experiment 2 target).
SELECT `id`, `number`, `status`, `amount`, `order_time`, `consignee`
FROM `orders`
WHERE `user_id` = 1
  AND (`order_time` < '2026-11-30 12:00:00'
       OR (`order_time` = '2026-11-30 12:00:00' AND `id` < 1000))
ORDER BY `order_time` DESC, `id` DESC
LIMIT 20;

-- [Q11] Bound Index: orders.idx_orders_status_time (status, order_time, id)
-- Purpose: Merchant live kitchen board polling pending/active orders within a time window.
SELECT `id`, `number`, `user_id`, `amount`, `order_time`, `estimated_delivery_time`
FROM `orders`
WHERE `status` = 2
  AND `order_time` >= '2026-11-01 00:00:00'
ORDER BY `order_time` ASC, `id` ASC
LIMIT 50;

-- [Q12] Bound Index: orders.idx_orders_user_status_amt (user_id, status, amount)
-- Purpose: Covering Index (Index-Only Scan) for customer lifetime spend & completed count.
SELECT COUNT(*) AS `completed_orders`, COALESCE(SUM(`amount`), 0.00) AS `total_spent`
FROM `orders`
WHERE `user_id` = 1 AND `status` = 5;

-- [Q13] Bound Index: order_detail.idx_order_detail_order (order_id, dish_id)
-- Purpose: Fetch all line items for an order receipt page.
SELECT `id`, `name`, `dish_flavor`, `number`, `amount`
FROM `order_detail`
WHERE `order_id` = 1;

-- [Q14] Bound Index: order_detail.idx_order_detail_dish_cov (dish_id, order_id, number, amount)
-- Purpose: Covering Index (Index-Only Scan) for single-dish lifetime sales & revenue.
SELECT `dish_id`, SUM(`number`) AS `units_sold`, SUM(`number` * `amount`) AS `gross_revenue`
FROM `order_detail`
WHERE `dish_id` = 1
GROUP BY `dish_id`;

-- [Q15a] Baseline JOIN Aggregation (Part B Experiment 3 - Live JOIN over OLTP tables)
-- Uses: idx_orders_status_time + idx_order_detail_order + dish PK
SELECT
  d.`category_id`,
  d.`id`                         AS `dish_id`,
  d.`name`                       AS `dish_name`,
  COUNT(DISTINCT o.`id`)         AS `total_orders`,
  SUM(od.`number`)               AS `total_quantity`,
  SUM(od.`number` * od.`amount`) AS `total_revenue`
FROM `orders` o
INNER JOIN `order_detail` od ON o.`id` = od.`order_id`
INNER JOIN `dish` d          ON od.`dish_id` = d.`id`
WHERE o.`status` = 5
  AND o.`order_time` >= '2026-11-01 00:00:00'
  AND o.`order_time` <  '2026-12-01 00:00:00'
GROUP BY d.`category_id`, d.`id`, d.`name`
ORDER BY `total_revenue` DESC
LIMIT 20;

-- [Q15b] Bound Index: daily_sales_summary.idx_daily_sales_date_cat_rev
-- Purpose: Pre-aggregated OLAP query (Part B Experiment 3 target).
SELECT
  `category_id`,
  `dish_id`,
  MAX(`dish_name`)      AS `dish_name`,
  SUM(`total_orders`)   AS `total_orders`,
  SUM(`total_quantity`) AS `total_quantity`,
  SUM(`total_revenue`)  AS `total_revenue`
FROM `daily_sales_summary`
WHERE `summary_date` >= '2026-11-01'
  AND `summary_date` <  '2026-12-01'
GROUP BY `category_id`, `dish_id`
ORDER BY `total_revenue` DESC
LIMIT 20;

-- ============================================================================
-- PART 3: PRE-AGGREGATION REFRESH STATEMENT (ETL / Scheduled Job)
-- ============================================================================
INSERT INTO `daily_sales_summary`
  (`summary_date`, `category_id`, `dish_id`, `dish_name`, `total_orders`, `total_quantity`, `total_revenue`)
SELECT
  DATE(o.`order_time`)           AS `summary_date`,
  d.`category_id`,
  d.`id`                         AS `dish_id`,
  d.`name`                       AS `dish_name`,
  COUNT(DISTINCT o.`id`)         AS `total_orders`,
  SUM(od.`number`)               AS `total_quantity`,
  SUM(od.`number` * od.`amount`) AS `total_revenue`
FROM `orders` o
INNER JOIN `order_detail` od ON o.`id` = od.`order_id`
INNER JOIN `dish` d          ON od.`dish_id` = d.`id`
WHERE o.`status` = 5
  AND od.`dish_id` IS NOT NULL
GROUP BY DATE(o.`order_time`), d.`category_id`, d.`id`, d.`name`
ON DUPLICATE KEY UPDATE
  `dish_name`      = VALUES(`dish_name`),
  `total_orders`   = VALUES(`total_orders`),
  `total_quantity` = VALUES(`total_quantity`),
  `total_revenue`  = VALUES(`total_revenue`);
