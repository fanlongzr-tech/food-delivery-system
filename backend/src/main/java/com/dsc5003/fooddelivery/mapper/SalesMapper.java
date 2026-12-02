package com.dsc5003.fooddelivery.mapper;

import org.apache.ibatis.annotations.Insert;

public interface SalesMapper {

    /**
     * ETL refresh copied verbatim from sql/02_views_and_queries.sql Part 3.
     * Idempotent through uk_daily_sales_date_dish.
     */
    @Insert("INSERT INTO daily_sales_summary "
            + "(summary_date, category_id, dish_id, dish_name, total_orders, total_quantity, total_revenue) "
            + "SELECT DATE(o.order_time) AS summary_date, d.category_id, d.id AS dish_id, d.name AS dish_name, "
            + "COUNT(DISTINCT o.id) AS total_orders, SUM(od.number) AS total_quantity, "
            + "SUM(od.number * od.amount) AS total_revenue "
            + "FROM orders o "
            + "INNER JOIN order_detail od ON o.id = od.order_id "
            + "INNER JOIN dish d ON od.dish_id = d.id "
            + "WHERE o.status = 5 AND od.dish_id IS NOT NULL "
            + "GROUP BY DATE(o.order_time), d.category_id, d.id, d.name "
            + "ON DUPLICATE KEY UPDATE dish_name = VALUES(dish_name), total_orders = VALUES(total_orders), "
            + "total_quantity = VALUES(total_quantity), total_revenue = VALUES(total_revenue)")
    int refreshSummary();
}
