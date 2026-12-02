package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.DishFlavor;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface DishFlavorMapper {

    /**
     * Q4: bound index uk_dish_flavor_dish_name (dish_id, name), leftmost prefix.
     */
    @Select("SELECT id, name, value FROM dish_flavor WHERE dish_id = #{dishId} ORDER BY id")
    List<DishFlavor> selectByDishId(@Param("dishId") Long dishId);
}
