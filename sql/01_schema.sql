-- ============================================================================
-- DSC5003 Group Project (Track 1)
-- Online Food Delivery System ("Meituan Waimai" / "HungryPanda" Reference)
-- File: sql/01_schema.sql
-- Target DBMS: MySQL 8.0+ (InnoDB, utf8mb4)
-- Description: Complete DDL for 11 core OLTP tables + 1 OLAP pre-aggregation
--              summary table, integrity constraints, and query-bound indexes.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `food_delivery_db`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `food_delivery_db`;

-- Ensure clean re-creation in reverse dependency order
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `daily_sales_summary`;
DROP TABLE IF EXISTS `order_detail`;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS `shopping_cart`;
DROP TABLE IF EXISTS `address_book`;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS `setmeal_dish`;
DROP TABLE IF EXISTS `setmeal`;
DROP TABLE IF EXISTS `dish_flavor`;
DROP TABLE IF EXISTS `dish`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `employee`;
SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- 1. employee: Back-office staff & restaurant administrators
-- ----------------------------------------------------------------------------
CREATE TABLE `employee` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key (Clustered)',
  `name`        VARCHAR(32)  NOT NULL COMMENT 'Full name',
  `username`    VARCHAR(32)  NOT NULL COMMENT 'Unique login username',
  `password`    VARCHAR(64)  NOT NULL COMMENT 'Salted/hashed password',
  `phone`       VARCHAR(16)  NOT NULL COMMENT 'Contact phone number',
  `sex`         TINYINT      NOT NULL DEFAULT 1 COMMENT '1=Male, 2=Female',
  `id_number`   VARCHAR(18)  NOT NULL COMMENT 'National/HK ID number',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=Active, 0=Disabled',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_user` BIGINT       NULL COMMENT 'Creator employee_id',
  `update_user` BIGINT       NULL COMMENT 'Last updater employee_id',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_username` (`username`),
  UNIQUE KEY `uk_employee_id_number` (`id_number`),
  CONSTRAINT `chk_employee_sex`    CHECK (`sex` IN (1, 2)),
  CONSTRAINT `chk_employee_status` CHECK (`status` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Restaurant management staff accounts';

-- ----------------------------------------------------------------------------
-- 2. category: Dish and combo (setmeal) categories
-- ----------------------------------------------------------------------------
CREATE TABLE `category` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `type`        TINYINT     NOT NULL COMMENT '1=Dish Category, 2=Setmeal Category',
  `name`        VARCHAR(32) NOT NULL COMMENT 'Unique category name',
  `sort`        INT         NOT NULL DEFAULT 0 COMMENT 'Display sort order (ascending)',
  `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '1=Enabled, 0=Disabled',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_user` BIGINT      NULL,
  `update_user` BIGINT      NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`),
  KEY `idx_category_type_status_sort` (`type`, `status`, `sort`),
  CONSTRAINT `chk_category_type`   CHECK (`type` IN (1, 2)),
  CONSTRAINT `chk_category_status` CHECK (`status` IN (0, 1)),
  CONSTRAINT `fk_category_create_emp` FOREIGN KEY (`create_user`) REFERENCES `employee` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_category_update_emp` FOREIGN KEY (`update_user`) REFERENCES `employee` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Menu categories for dishes and setmeals';

-- ----------------------------------------------------------------------------
-- 3. dish: Individual menu items with inventory tracking for concurrency tests
-- ----------------------------------------------------------------------------
CREATE TABLE `dish` (
  `id`          BIGINT         NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `name`        VARCHAR(64)    NOT NULL COMMENT 'Unique dish name',
  `category_id` BIGINT         NOT NULL COMMENT 'FK -> category.id',
  `price`       DECIMAL(10, 2) NOT NULL COMMENT 'Unit selling price',
  `image`       VARCHAR(255)   NOT NULL DEFAULT '' COMMENT 'Dish image URL',
  `description` VARCHAR(255)   NOT NULL DEFAULT '' COMMENT 'Dish description',
  `status`      TINYINT        NOT NULL DEFAULT 1 COMMENT '1=On Sale, 0=Off Sale',
  `stock`       INT            NOT NULL DEFAULT 100 COMMENT 'Available daily stock',
  `sort`        INT            NOT NULL DEFAULT 0 COMMENT 'Display order within category',
  `create_time` DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_user` BIGINT         NULL,
  `update_user` BIGINT         NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dish_name` (`name`),
  KEY `idx_dish_cat_status_sort` (`category_id`, `status`, `sort`),
  CONSTRAINT `chk_dish_price`  CHECK (`price` >= 0),
  CONSTRAINT `chk_dish_status` CHECK (`status` IN (0, 1)),
  CONSTRAINT `chk_dish_stock`  CHECK (`stock` >= 0),
  CONSTRAINT `fk_dish_category`   FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_dish_create_emp` FOREIGN KEY (`create_user`) REFERENCES `employee` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_dish_update_emp` FOREIGN KEY (`update_user`) REFERENCES `employee` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Individual menu dishes with stock control';

-- ----------------------------------------------------------------------------
-- 4. dish_flavor: Customization options per dish (Weak entity wrt dish)
-- ----------------------------------------------------------------------------
CREATE TABLE `dish_flavor` (
  `id`      BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `dish_id` BIGINT       NOT NULL COMMENT 'Owner dish FK -> dish.id',
  `name`    VARCHAR(32)  NOT NULL COMMENT 'Flavor dimension (e.g. Spiciness)',
  `value`   VARCHAR(255) NOT NULL COMMENT 'JSON/CSV option list (e.g. ["Mild","Hot"])',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dish_flavor_dish_name` (`dish_id`, `name`),
  CONSTRAINT `fk_dish_flavor_dish` FOREIGN KEY (`dish_id`) REFERENCES `dish` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Dish flavor customization options';

-- ----------------------------------------------------------------------------
-- 5. setmeal: Combo / set meal bundles
-- ----------------------------------------------------------------------------
CREATE TABLE `setmeal` (
  `id`          BIGINT         NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `category_id` BIGINT         NOT NULL COMMENT 'FK -> category.id',
  `name`        VARCHAR(64)    NOT NULL COMMENT 'Unique setmeal name',
  `price`       DECIMAL(10, 2) NOT NULL COMMENT 'Bundle price',
  `status`      TINYINT        NOT NULL DEFAULT 1 COMMENT '1=On Sale, 0=Off Sale',
  `stock`       INT            NOT NULL DEFAULT 100 COMMENT 'Available bundle stock',
  `description` VARCHAR(255)   NOT NULL DEFAULT '',
  `image`       VARCHAR(255)   NOT NULL DEFAULT '',
  `create_time` DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_user` BIGINT         NULL,
  `update_user` BIGINT         NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_setmeal_name` (`name`),
  KEY `idx_setmeal_cat_status` (`category_id`, `status`),
  CONSTRAINT `chk_setmeal_price`  CHECK (`price` >= 0),
  CONSTRAINT `chk_setmeal_status` CHECK (`status` IN (0, 1)),
  CONSTRAINT `chk_setmeal_stock`  CHECK (`stock` >= 0),
  CONSTRAINT `fk_setmeal_category`   FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_setmeal_create_emp` FOREIGN KEY (`create_user`) REFERENCES `employee` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_setmeal_update_emp` FOREIGN KEY (`update_user`) REFERENCES `employee` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Combo / setmeal offerings';

-- ----------------------------------------------------------------------------
-- 6. setmeal_dish: M:N association between setmeal and dish (with snapshot)
-- ----------------------------------------------------------------------------
CREATE TABLE `setmeal_dish` (
  `id`         BIGINT         NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `setmeal_id` BIGINT         NOT NULL COMMENT 'FK -> setmeal.id',
  `dish_id`    BIGINT         NOT NULL COMMENT 'FK -> dish.id',
  `name`       VARCHAR(64)    NOT NULL COMMENT 'Denormalized dish name snapshot',
  `price`      DECIMAL(10, 2) NOT NULL COMMENT 'Denormalized dish unit price snapshot',
  `copies`     INT            NOT NULL DEFAULT 1 COMMENT 'Quantity of dish in bundle',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_setmeal_dish_pair` (`setmeal_id`, `dish_id`),
  KEY `idx_setmeal_dish_dish` (`dish_id`, `setmeal_id`),
  CONSTRAINT `chk_setmeal_dish_price`  CHECK (`price` >= 0),
  CONSTRAINT `chk_setmeal_dish_copies` CHECK (`copies` > 0),
  CONSTRAINT `fk_setmeal_dish_setmeal` FOREIGN KEY (`setmeal_id`) REFERENCES `setmeal` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_setmeal_dish_dish`    FOREIGN KEY (`dish_id`)    REFERENCES `dish` (`id`)    ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Setmeal-to-dish composition junction table';

-- ----------------------------------------------------------------------------
-- 7. user: Customer accounts
-- ----------------------------------------------------------------------------
CREATE TABLE `user` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `openid`      VARCHAR(64)  NOT NULL COMMENT 'Unique third-party/WeChat OpenID',
  `name`        VARCHAR(32)  NOT NULL DEFAULT '' COMMENT 'Display nickname',
  `phone`       VARCHAR(16)  NULL COMMENT 'Bound mobile phone',
  `sex`         TINYINT      NULL COMMENT '1=Male, 2=Female',
  `id_number`   VARCHAR(18)  NULL,
  `avatar`      VARCHAR(500) NOT NULL DEFAULT '',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_openid` (`openid`),
  KEY `idx_user_phone` (`phone`),
  CONSTRAINT `chk_user_sex` CHECK (`sex` IS NULL OR `sex` IN (1, 2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Customer user accounts';

-- ----------------------------------------------------------------------------
-- 8. address_book: Customer delivery addresses (Weak entity wrt user)
-- ----------------------------------------------------------------------------
CREATE TABLE `address_book` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `user_id`       BIGINT       NOT NULL COMMENT 'Owner FK -> user.id',
  `consignee`     VARCHAR(50)  NOT NULL COMMENT 'Recipient name',
  `sex`           TINYINT      NOT NULL DEFAULT 1 COMMENT '1=Male, 2=Female',
  `phone`         VARCHAR(16)  NOT NULL COMMENT 'Recipient phone',
  `province_code` VARCHAR(12)  NULL,
  `province_name` VARCHAR(32)  NULL,
  `city_code`     VARCHAR(12)  NULL,
  `city_name`     VARCHAR(32)  NULL,
  `district_code` VARCHAR(12)  NULL,
  `district_name` VARCHAR(32)  NULL,
  `detail`        VARCHAR(200) NOT NULL COMMENT 'Street/building/unit detail',
  `label`         VARCHAR(32)  NULL COMMENT 'Tag e.g. Home, Office, Dorm',
  `is_default`    TINYINT      NOT NULL DEFAULT 0 COMMENT '1=Default, 0=Non-default',
  PRIMARY KEY (`id`),
  KEY `idx_address_user_default` (`user_id`, `is_default`),
  CONSTRAINT `chk_address_sex`     CHECK (`sex` IN (1, 2)),
  CONSTRAINT `chk_address_default` CHECK (`is_default` IN (0, 1)),
  CONSTRAINT `fk_address_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Customer delivery address book';

-- ----------------------------------------------------------------------------
-- 9. shopping_cart: Active customer shopping cart items
-- ----------------------------------------------------------------------------
CREATE TABLE `shopping_cart` (
  `id`          BIGINT         NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `name`        VARCHAR(64)    NOT NULL COMMENT 'Denormalized item name',
  `image`       VARCHAR(255)   NOT NULL DEFAULT '',
  `user_id`     BIGINT         NOT NULL COMMENT 'Owner FK -> user.id',
  `dish_id`     BIGINT         NULL COMMENT 'FK -> dish.id (XOR with setmeal_id)',
  `setmeal_id`  BIGINT         NULL COMMENT 'FK -> setmeal.id (XOR with dish_id)',
  `dish_flavor` VARCHAR(64)    NULL COMMENT 'Selected flavor string',
  `number`      INT            NOT NULL DEFAULT 1 COMMENT 'Item quantity',
  `amount`      DECIMAL(10, 2) NOT NULL COMMENT 'Unit price in cart',
  `create_time` DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_cart_user_dish_setmeal` (`user_id`, `dish_id`, `setmeal_id`),
  CONSTRAINT `chk_cart_number`   CHECK (`number` > 0),
  CONSTRAINT `chk_cart_amount`   CHECK (`amount` >= 0),
  CONSTRAINT `chk_cart_item_xor` CHECK (
    (`dish_id` IS NOT NULL AND `setmeal_id` IS NULL) OR
    (`dish_id` IS NULL AND `setmeal_id` IS NOT NULL)
  ),
  CONSTRAINT `fk_cart_user`    FOREIGN KEY (`user_id`)    REFERENCES `user` (`id`)    ON DELETE CASCADE,
  CONSTRAINT `fk_cart_dish`    FOREIGN KEY (`dish_id`)    REFERENCES `dish` (`id`)    ON DELETE CASCADE,
  CONSTRAINT `fk_cart_setmeal` FOREIGN KEY (`setmeal_id`) REFERENCES `setmeal` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Transient customer shopping cart';

-- ----------------------------------------------------------------------------
-- 10. orders: Customer food delivery orders
-- ----------------------------------------------------------------------------
CREATE TABLE `orders` (
  `id`                      BIGINT         NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `number`                  VARCHAR(50)    NOT NULL COMMENT 'Unique business order number',
  `status`                  TINYINT        NOT NULL DEFAULT 1 COMMENT '1=Pending,2=ToAccept,3=Accepted,4=Delivering,5=Completed,6=Cancelled',
  `user_id`                 BIGINT         NOT NULL COMMENT 'Customer FK -> user.id',
  `address_book_id`         BIGINT         NOT NULL COMMENT 'FK -> address_book.id',
  `order_time`              DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Order placement timestamp',
  `checkout_time`           DATETIME       NULL COMMENT 'Payment completion timestamp',
  `pay_method`              TINYINT        NOT NULL DEFAULT 1 COMMENT '1=WeChat Pay, 2=Alipay',
  `pay_status`              TINYINT        NOT NULL DEFAULT 0 COMMENT '0=Unpaid, 1=Paid, 2=Refunded',
  `amount`                  DECIMAL(10, 2) NOT NULL COMMENT 'Denormalized total order amount',
  `remark`                  VARCHAR(100)   NULL,
  `phone`                   VARCHAR(16)    NOT NULL COMMENT 'Snapshot recipient phone',
  `address`                 VARCHAR(255)   NOT NULL COMMENT 'Snapshot full delivery address',
  `user_name`               VARCHAR(32)    NULL COMMENT 'Snapshot user name',
  `consignee`               VARCHAR(50)    NOT NULL COMMENT 'Snapshot recipient name',
  `cancel_reason`           VARCHAR(255)   NULL,
  `rejection_reason`        VARCHAR(255)   NULL,
  `cancel_time`             DATETIME       NULL,
  `estimated_delivery_time` DATETIME       NULL,
  `delivery_status`         TINYINT        NOT NULL DEFAULT 1 COMMENT '1=Immediate, 0=Scheduled',
  `delivery_time`           DATETIME       NULL,
  `pack_amount`             DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
  `tableware_number`        INT            NOT NULL DEFAULT 0,
  `tableware_status`        TINYINT        NOT NULL DEFAULT 1 COMMENT '1=By meal count, 0=Custom',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_orders_number` (`number`),
  KEY `idx_orders_user_time_id`     (`user_id`, `order_time` DESC, `id` DESC),
  KEY `idx_orders_status_time`      (`status`, `order_time`, `id`),
  KEY `idx_orders_user_status_amt`  (`user_id`, `status`, `amount`),
  CONSTRAINT `chk_orders_status`     CHECK (`status` BETWEEN 1 AND 6),
  CONSTRAINT `chk_orders_pay_method` CHECK (`pay_method` IN (1, 2)),
  CONSTRAINT `chk_orders_pay_status` CHECK (`pay_status` IN (0, 1, 2)),
  CONSTRAINT `chk_orders_amount`     CHECK (`amount` >= 0),
  CONSTRAINT `chk_orders_pack`       CHECK (`pack_amount` >= 0),
  CONSTRAINT `chk_orders_tableware`  CHECK (`tableware_number` >= 0),
  CONSTRAINT `fk_orders_user`    FOREIGN KEY (`user_id`)         REFERENCES `user` (`id`)         ON DELETE RESTRICT,
  CONSTRAINT `fk_orders_address` FOREIGN KEY (`address_book_id`) REFERENCES `address_book` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Customer orders with immutable delivery snapshots';

-- ----------------------------------------------------------------------------
-- 11. order_detail: Order line items (Weak entity wrt orders)
-- ----------------------------------------------------------------------------
CREATE TABLE `order_detail` (
  `id`          BIGINT         NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `name`        VARCHAR(64)    NOT NULL COMMENT 'Immutable item name snapshot',
  `image`       VARCHAR(255)   NOT NULL DEFAULT '',
  `order_id`    BIGINT         NOT NULL COMMENT 'Owner FK -> orders.id',
  `dish_id`     BIGINT         NULL COMMENT 'FK -> dish.id (XOR with setmeal_id)',
  `setmeal_id`  BIGINT         NULL COMMENT 'FK -> setmeal.id (XOR with dish_id)',
  `dish_flavor` VARCHAR(64)    NULL,
  `number`      INT            NOT NULL DEFAULT 1 COMMENT 'Quantity ordered',
  `amount`      DECIMAL(10, 2) NOT NULL COMMENT 'Immutable unit price snapshot at order time',
  PRIMARY KEY (`id`),
  KEY `idx_order_detail_order`      (`order_id`, `dish_id`),
  KEY `idx_order_detail_dish_cov`   (`dish_id`, `order_id`, `number`, `amount`),
  KEY `idx_order_detail_setmeal`    (`setmeal_id`),
  CONSTRAINT `chk_order_detail_number`   CHECK (`number` > 0),
  CONSTRAINT `chk_order_detail_amount`   CHECK (`amount` >= 0),
  CONSTRAINT `chk_order_detail_item_xor` CHECK (
    (`dish_id` IS NOT NULL AND `setmeal_id` IS NULL) OR
    (`dish_id` IS NULL AND `setmeal_id` IS NOT NULL)
  ),
  CONSTRAINT `fk_order_detail_order`   FOREIGN KEY (`order_id`)   REFERENCES `orders` (`id`)  ON DELETE CASCADE,
  CONSTRAINT `fk_order_detail_dish`    FOREIGN KEY (`dish_id`)    REFERENCES `dish` (`id`)    ON DELETE RESTRICT,
  CONSTRAINT `fk_order_detail_setmeal` FOREIGN KEY (`setmeal_id`) REFERENCES `setmeal` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Order line-item snapshots';

-- ----------------------------------------------------------------------------
-- 12. daily_sales_summary: Controlled Pre-Aggregated OLAP Table
--     (Supports Part B Experiment 3: Multi-table JOIN vs Pre-aggregation)
-- ----------------------------------------------------------------------------
CREATE TABLE `daily_sales_summary` (
  `id`             BIGINT         NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `summary_date`   DATE           NOT NULL COMMENT 'Calendar date of completed orders',
  `category_id`    BIGINT         NOT NULL COMMENT 'Denormalized category_id',
  `dish_id`        BIGINT         NOT NULL COMMENT 'FK -> dish.id',
  `dish_name`      VARCHAR(64)    NOT NULL COMMENT 'Denormalized dish name',
  `total_orders`   INT            NOT NULL DEFAULT 0 COMMENT 'Distinct completed order count',
  `total_quantity` INT            NOT NULL DEFAULT 0 COMMENT 'Sum of item quantities sold',
  `total_revenue`  DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT 'Sum of line-item revenue',
  `updated_at`     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_daily_sales_date_dish` (`summary_date`, `dish_id`),
  KEY `idx_daily_sales_date_cat_rev` (`summary_date`, `category_id`, `total_revenue`),
  CONSTRAINT `fk_daily_sales_cat`  FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_daily_sales_dish` FOREIGN KEY (`dish_id`)     REFERENCES `dish` (`id`)     ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Pre-aggregated daily dish sales summary for OLAP acceleration';
