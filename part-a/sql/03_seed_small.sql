-- ============================================================================
-- DSC5003 Group Project (Track 1)
-- File: sql/03_seed_small.sql
-- Description: Small sanity-check seed dataset covering all 11 core tables
--              plus daily_sales_summary refresh.
-- ============================================================================

USE `food_delivery_db`;

INSERT INTO `employee` (`id`, `name`, `username`, `password`, `phone`, `sex`, `id_number`, `status`) VALUES
(1, 'Admin Manager', 'admin', 'e10adc3949ba59abbe56e057f20f883e', '13800000001', 1, '440301199001010011', 1),
(2, 'Chef Wang',     'wang',  'e10adc3949ba59abbe56e057f20f883e', '13800000002', 1, '440301199205050022', 1);

INSERT INTO `category` (`id`, `type`, `name`, `sort`, `status`, `create_user`, `update_user`) VALUES
(1, 1, 'Sichuan Classics', 1, 1, 1, 1),
(2, 1, 'Beverages',        2, 1, 1, 1),
(3, 1, 'Noodles & Rice',   3, 1, 1, 1),
(4, 2, 'Value Combos',     4, 1, 1, 1);

INSERT INTO `dish` (`id`, `name`, `category_id`, `price`, `image`, `description`, `status`, `stock`, `sort`, `create_user`, `update_user`) VALUES
(1, 'Kung Pao Chicken',   1, 38.00, 'kungpao.jpg', 'Classic diced chicken with peanuts and chili', 1, 120, 1, 1, 1),
(2, 'Mapo Tofu',          1, 26.00, 'mapotofu.jpg','Silky tofu in spicy bean sauce',               1, 150, 2, 1, 1),
(3, 'Iced Lemon Tea',     2, 14.00, 'lemontea.jpg','Hong Kong style fresh lemon black tea',        1, 200, 1, 1, 1),
(4, 'Braised Beef Noodle',3, 34.00, 'beefndl.jpg', 'Slow-simmered beef brisket noodle soup',       1, 80,  1, 1, 1);

INSERT INTO `dish_flavor` (`id`, `dish_id`, `name`, `value`) VALUES
(1, 1, 'Spiciness', '["Mild","Medium","Extra Spicy"]'),
(2, 2, 'Spiciness', '["Mild","Medium","Sichuan Hot"]'),
(3, 3, 'Ice Level', '["Less Ice","Normal Ice","No Ice"]'),
(4, 3, 'Sweetness', '["Half Sugar","Standard Sugar"]');

INSERT INTO `setmeal` (`id`, `category_id`, `name`, `price`, `status`, `stock`, `description`, `image`, `create_user`, `update_user`) VALUES
(1, 4, 'Solo Sichuan Combo', 46.00, 1, 60, 'Kung Pao Chicken + Iced Lemon Tea', 'combo1.jpg', 1, 1);

INSERT INTO `setmeal_dish` (`id`, `setmeal_id`, `dish_id`, `name`, `price`, `copies`) VALUES
(1, 1, 1, 'Kung Pao Chicken', 38.00, 1),
(2, 1, 3, 'Iced Lemon Tea',   14.00, 1);

INSERT INTO `user` (`id`, `openid`, `name`, `phone`, `sex`, `avatar`) VALUES
(1, 'wx_openid_alice_001', 'Alice Chen', '13800138001', 2, 'alice.png'),
(2, 'wx_openid_bob_002',   'Bob Li',     '13800138002', 1, 'bob.png');

INSERT INTO `address_book` (`id`, `user_id`, `consignee`, `sex`, `phone`, `province_code`, `province_name`, `city_code`, `city_name`, `district_code`, `district_name`, `detail`, `label`, `is_default`) VALUES
(1, 1, 'Alice Chen', 2, '13800138001', '810000', 'Hong Kong', '810100', 'Kowloon', '810105', 'Kowloon Tong', '83 Tat Chee Ave, CityU Hall 3', 'School', 1),
(2, 2, 'Bob Li',     1, '13800138002', '810000', 'Hong Kong', '810100', 'Kowloon', '810102', 'Mong Kok',     '128 Nathan Road Apt 8B',        'Home',   1);

INSERT INTO `shopping_cart` (`id`, `name`, `image`, `user_id`, `dish_id`, `setmeal_id`, `dish_flavor`, `number`, `amount`) VALUES
(1, 'Kung Pao Chicken', 'kungpao.jpg', 1, 1, NULL, 'Medium', 1, 38.00);

INSERT INTO `orders` (`id`, `number`, `status`, `user_id`, `address_book_id`, `order_time`, `checkout_time`, `pay_method`, `pay_status`, `amount`, `remark`, `phone`, `address`, `user_name`, `consignee`, `pack_amount`, `tableware_number`, `tableware_status`) VALUES
(1, 'ORD202611250001', 5, 1, 1, '2026-11-25 12:10:00', '2026-11-25 12:10:20', 1, 1, 54.00, 'No peanuts please', '13800138001', 'Hong Kong Kowloon Kowloon Tong 83 Tat Chee Ave, CityU Hall 3', 'Alice Chen', 'Alice Chen', 2.00, 1, 1),
(2, 'ORD202611260002', 2, 2, 2, '2026-11-26 18:30:00', '2026-11-26 18:30:15', 2, 1, 36.00, 'Ring bell',         '13800138002', 'Hong Kong Kowloon Mong Kok 128 Nathan Road Apt 8B',             'Bob Li',     'Bob Li',     2.00, 1, 1);

INSERT INTO `order_detail` (`id`, `name`, `image`, `order_id`, `dish_id`, `setmeal_id`, `dish_flavor`, `number`, `amount`) VALUES
(1, 'Kung Pao Chicken', 'kungpao.jpg', 1, 1, NULL, 'Medium',   1, 38.00),
(2, 'Iced Lemon Tea',   'lemontea.jpg',1, 3, NULL, 'Less Ice', 1, 14.00),
(3, 'Braised Beef Noodle','beefndl.jpg',2,4, NULL, NULL,       1, 34.00);
