package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.Dish;
import com.dsc5003.fooddelivery.model.vo.MenuRow;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface DishMapper {

    /**
     * Q2: bound index idx_dish_cat_status_sort (category_id, status, sort).
     */
    @Select("SELECT id, name, price, stock, image, description FROM dish "
            + "WHERE category_id = #{categoryId} AND status = 1 ORDER BY sort ASC")
    List<Dish> selectOnSaleByCategory(@Param("categoryId") Long categoryId);

    /**
     * GET /menu uses the v_active_menu view (logical data independence).
     */
    @Select("SELECT dish_id, dish_name, price, stock, image, description, dish_sort, "
            + "category_id, category_name, category_sort FROM v_active_menu")
    List<MenuRow> selectMenuView();

    @Select("SELECT id, name, category_id, price, image, description, status, stock, sort "
            + "FROM dish WHERE id = #{id}")
    Dish selectById(@Param("id") Long id);

    /**
     * Current read used to build the 42201 details with fresh stock values.
     */
    @Select("SELECT id, name, price, status, stock FROM dish WHERE id = #{id} FOR UPDATE")
    Dish selectForUpdate(@Param("id") Long id);

    /**
     * atomic strategy: single-statement current read + X lock; affected rows decides success.
     */
    @Update("UPDATE dish SET stock = stock - #{n} WHERE id = #{id} AND stock >= #{n}")
    int deductAtomic(@Param("id") Long id, @Param("n") int n);

    /**
     * Restore uses a relative update so it can never write an expired absolute value.
     */
    @Update("UPDATE dish SET stock = stock + #{n} WHERE id = #{id}")
    int restore(@Param("id") Long id, @Param("n") int n);
}
