package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.SetmealDish;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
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

    @Insert("INSERT INTO setmeal_dish (setmeal_id, dish_id, name, price, copies) "
            + "VALUES (#{setmealId}, #{dishId}, #{name}, #{price}, #{copies})")
    int insert(SetmealDish item);

    @Delete("DELETE FROM setmeal_dish WHERE setmeal_id = #{setmealId}")
    int deleteBySetmealId(@Param("setmealId") Long setmealId);

    /**
     * Q6: active combos that reference a dish; run before off-sale or delete.
     */
    @Select("SELECT s.id, s.category_id, s.name, s.price, s.status, s.stock, s.description, s.image "
            + "FROM setmeal_dish sd INNER JOIN setmeal s ON sd.setmeal_id = s.id "
            + "WHERE sd.dish_id = #{dishId} AND s.status = 1 ORDER BY s.id")
    List<com.dsc5003.fooddelivery.model.entity.Setmeal> selectActiveSetmealsByDish(
            @Param("dishId") Long dishId);
}
