package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.Orders;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface OrderMapper {

    @Insert("INSERT INTO orders (number, status, user_id, address_book_id, order_time, pay_method, pay_status, "
            + "amount, remark, phone, address, user_name, consignee, delivery_status, pack_amount, "
            + "tableware_number, tableware_status) "
            + "VALUES (#{number}, #{status}, #{userId}, #{addressBookId}, #{orderTime}, #{payMethod}, #{payStatus}, "
            + "#{amount}, #{remark}, #{phone}, #{address}, #{userName}, #{consignee}, #{deliveryStatus}, "
            + "#{packAmount}, #{tablewareNumber}, #{tablewareStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Orders order);

    @Select("SELECT * FROM orders WHERE number = #{number}")
    Orders selectByNumber(@Param("number") String number);

    @Select("SELECT * FROM orders WHERE id = #{id}")
    Orders selectById(@Param("id") Long id);

    @Select("SELECT * FROM orders WHERE id = #{id} AND user_id = #{userId}")
    Orders selectByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * Q10a: bound index idx_orders_user_time_id (user_id, order_time DESC, id DESC).
     */
    @Select("SELECT id, number, status, pay_status, amount, order_time, consignee, user_id "
            + "FROM orders WHERE user_id = #{userId} ORDER BY order_time DESC, id DESC LIMIT #{size} OFFSET #{offset}")
    List<Orders> selectPageOffset(@Param("userId") Long userId, @Param("size") int size, @Param("offset") int offset);

    @Select("SELECT COUNT(*) FROM orders WHERE user_id = #{userId}")
    long countByUser(@Param("userId") Long userId);

    /**
     * Q10b: keyset pagination over idx_orders_user_time_id.
     * status is an optional M1 filter; the cursor tuple is (order_time, id).
     */
    @Select("<script>"
            + "SELECT id, number, status, pay_status, amount, order_time, consignee, user_id "
            + "FROM orders WHERE user_id = #{userId} "
            + "<if test='status != null'> AND status = #{status}</if>"
            + "<if test='cursorTime != null'> AND (order_time &lt; #{cursorTime} "
            + "OR (order_time = #{cursorTime} AND id &lt; #{cursorId}))</if>"
            + " ORDER BY order_time DESC, id DESC LIMIT #{limit}"
            + "</script>")
    List<Orders> selectPageKeyset(@Param("userId") Long userId,
                                  @Param("status") Integer status,
                                  @Param("cursorTime") LocalDateTime cursorTime,
                                  @Param("cursorId") Long cursorId,
                                  @Param("limit") int limit);

    /**
     * Q12: covering index idx_orders_user_status_amt (user_id, status, amount).
     */
    @Select("SELECT COUNT(*) AS completed_orders, COALESCE(SUM(amount), 0.00) AS total_spent "
            + "FROM orders WHERE user_id = #{userId} AND status = 5")
    com.dsc5003.fooddelivery.model.vo.UserStatsRow selectUserStats(@Param("userId") Long userId);

    @Select("SELECT id FROM orders WHERE status = 1 AND order_time < #{cutoff} "
            + "ORDER BY order_time ASC LIMIT #{limit}")
    List<Long> selectExpiredUnpaid(@Param("cutoff") LocalDateTime cutoff, @Param("limit") int limit);

    @Update("UPDATE orders SET status = 6, cancel_time = NOW(), cancel_reason = #{reason} "
            + "WHERE id = #{id} AND status = 1 AND order_time < #{cutoff}")
    int cancelExpired(@Param("id") Long id, @Param("cutoff") LocalDateTime cutoff,
                      @Param("reason") String reason);

    /**
     * Q11: bound index idx_orders_status_time (status, order_time, id).
     * Status is optional on the admin board; when present the index is used end-to-end.
     */
    @Select("<script>"
            + "SELECT id, number, status, pay_status, amount, order_time, consignee, phone, user_id "
            + "FROM orders WHERE 1 = 1 "
            + "<if test='status != null'> AND status = #{status}</if>"
            + "<if test='from != null'> AND order_time &gt;= #{from}</if>"
            + "<if test='to != null'> AND order_time &lt; #{to}</if>"
            + " ORDER BY order_time ASC, id ASC LIMIT #{size}"
            + "</script>")
    List<Orders> selectBoard(@Param("status") Integer status,
                             @Param("from") LocalDateTime from,
                             @Param("to") LocalDateTime to,
                             @Param("size") int size);

    @Select("SELECT o.*, u.name AS customer_nickname FROM orders o "
            + "INNER JOIN `user` u ON o.user_id = u.id WHERE o.id = #{id}")
    Orders selectAdminDetail(@Param("id") Long id);

    /**
     * Pay transition 1 -> 2. Affected rows decides whether the caller won the race.
     */
    @Update("UPDATE orders SET status = 2, pay_status = 1, checkout_time = NOW() "
            + "WHERE id = #{id} AND user_id = #{userId} AND status = 1")
    int pay(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * Customer cancel, allowed from 1 (Pending) and 2 (ToAccept) only.
     * The status flip is the gate: only the transaction that flips it restores stock.
     */
    @Update("UPDATE orders SET status = 6, cancel_time = NOW(), cancel_reason = #{reason}, "
            + "pay_status = IF(pay_status = 1, 2, pay_status) "
            + "WHERE id = #{id} AND user_id = #{userId} AND status IN (1, 2)")
    int cancelByUser(@Param("id") Long id, @Param("userId") Long userId, @Param("reason") String reason);

    /**
     * Merchant rejects only from 2 (ToAccept).
     */
    @Update("UPDATE orders SET status = 6, cancel_time = NOW(), rejection_reason = #{reason}, "
            + "pay_status = IF(pay_status = 1, 2, pay_status) "
            + "WHERE id = #{id} AND status = 2")
    int reject(@Param("id") Long id, @Param("reason") String reason);

    /**
     * Conditional status transition used by accept (2->3), deliver (3->4) and admin cancel (M1).
     */
    @Update("UPDATE orders SET status = #{to} WHERE id = #{id} AND status = #{from}")
    int transition(@Param("id") Long id, @Param("from") int from, @Param("to") int to);

    @Update("UPDATE orders SET status = 5, delivery_time = NOW() WHERE id = #{id} AND status = 4")
    int complete(@Param("id") Long id);

    @Select("SELECT id, user_id, status, pay_status FROM orders WHERE id = #{id}")
    Orders selectStatusById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM orders WHERE order_time >= #{start}")
    long countToday(@Param("start") LocalDateTime start);

    @Select("SELECT COALESCE(SUM(amount), 0.00) FROM orders "
            + "WHERE order_time >= #{start} AND pay_status = 1 AND status <> 6")
    BigDecimal revenueToday(@Param("start") LocalDateTime start);

    @Select("SELECT COUNT(*) FROM orders WHERE status = 2")
    long countPending();
}
