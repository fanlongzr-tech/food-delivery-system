package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.vo.DailySalesRow;
import com.dsc5003.fooddelivery.model.vo.DishSalesRow;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface SalesMapper {

    String Q12_SQL = "SELECT COUNT(*) AS completed_orders, COALESCE(SUM(amount), 0.00) AS total_spent "
            + "FROM orders WHERE user_id = #{userId} AND status = 5";

    String Q14_SQL = "SELECT dish_id, SUM(number) AS units_sold, SUM(number * amount) AS gross_revenue "
            + "FROM order_detail WHERE dish_id = #{dishId} GROUP BY dish_id";

    String Q15A_SQL = "SELECT d.category_id, d.id AS dish_id, d.name AS dish_name, "
            + "COUNT(DISTINCT o.id) AS total_orders, SUM(od.number) AS total_quantity, "
            + "SUM(od.number * od.amount) AS total_revenue "
            + "FROM orders o INNER JOIN order_detail od ON o.id = od.order_id "
            + "INNER JOIN dish d ON od.dish_id = d.id "
            + "WHERE o.status = 5 AND o.order_time >= #{from} AND o.order_time < #{to} "
            + "GROUP BY d.category_id, d.id, d.name ORDER BY total_revenue DESC LIMIT 50";

    String Q15B_SQL = "SELECT category_id, dish_id, MAX(dish_name) AS dish_name, "
            + "SUM(total_orders) AS total_orders, SUM(total_quantity) AS total_quantity, "
            + "SUM(total_revenue) AS total_revenue FROM daily_sales_summary "
            + "WHERE summary_date >= #{from} AND summary_date < #{to} "
            + "GROUP BY category_id, dish_id ORDER BY total_revenue DESC LIMIT 50";

    @Select(Q14_SQL)
    DishSalesRow selectDishSales(@Param("dishId") Long dishId);

    @Select(Q15A_SQL)
    List<DailySalesRow> selectDailyLive(@Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);

    @Select(Q15B_SQL)
    List<DailySalesRow> selectDailyPreagg(@Param("from") LocalDate from,
                                          @Param("to") LocalDate to);

    @Select("EXPLAIN " + Q12_SQL)
    List<Map<String, Object>> explainUserStats(@Param("userId") Long userId);

    @Select("EXPLAIN " + Q14_SQL)
    List<Map<String, Object>> explainDishSales(@Param("dishId") Long dishId);

    @Select("EXPLAIN " + Q15A_SQL)
    List<Map<String, Object>> explainDailyLive(@Param("from") LocalDateTime from,
                                               @Param("to") LocalDateTime to);

    @Select("EXPLAIN " + Q15B_SQL)
    List<Map<String, Object>> explainDailyPreagg(@Param("from") LocalDate from,
                                                 @Param("to") LocalDate to);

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
