package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.OrderDetail;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface OrderDetailMapper {

    @Insert("<script>"
            + "INSERT INTO order_detail (name, image, order_id, dish_id, setmeal_id, dish_flavor, number, amount) VALUES "
            + "<foreach collection='items' item='i' separator=','>"
            + "(#{i.name}, #{i.image}, #{i.orderId}, #{i.dishId}, #{i.setmealId}, #{i.dishFlavor}, #{i.number}, #{i.amount})"
            + "</foreach>"
            + "</script>")
    int batchInsert(@Param("items") List<OrderDetail> items);

    /**
     * Q13: bound index idx_order_detail_order (order_id, dish_id).
     */
    @Select("SELECT id, name, image, order_id, dish_id, setmeal_id, dish_flavor, number, amount "
            + "FROM order_detail WHERE order_id = #{orderId} ORDER BY id")
    List<OrderDetail> selectByOrderId(@Param("orderId") Long orderId);
}
