package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.SetmealDish;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SetmealDishMapper {

    /**
     * Setmeal detail uses uk_setmeal_dish_pair (setmeal_id, dish_id) leftmost prefix.
     */
    @Select("SELECT sd.id, sd.setmeal_id, sd.dish_id, sd.name, sd.price, sd.copies, d.image "
            + "FROM setmeal_dish sd INNER JOIN dish d ON sd.dish_id = d.id "
            + "WHERE sd.setmeal_id = #{setmealId} ORDER BY sd.id")
    List<SetmealDish> selectBySetmealId(@Param("setmealId") Long setmealId);
}
