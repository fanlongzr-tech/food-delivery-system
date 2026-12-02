package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.Setmeal;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface SetmealMapper {

    /**
     * Q5: bound index idx_setmeal_cat_status (category_id, status).
     */
    @Select("SELECT id, name, price, stock, image, description FROM setmeal "
            + "WHERE category_id = #{categoryId} AND status = 1")
    List<Setmeal> selectOnSaleByCategory(@Param("categoryId") Long categoryId);

    @Select("SELECT id, category_id, name, price, status, stock, description, image "
            + "FROM setmeal WHERE id = #{id}")
    Setmeal selectById(@Param("id") Long id);

    @Select("SELECT id, name, price, status, stock FROM setmeal WHERE id = #{id} FOR UPDATE")
    Setmeal selectForUpdate(@Param("id") Long id);

    @Update("UPDATE setmeal SET stock = stock - #{n} WHERE id = #{id} AND stock >= #{n}")
    int deductAtomic(@Param("id") Long id, @Param("n") int n);

    @Update("UPDATE setmeal SET stock = stock + #{n} WHERE id = #{id}")
    int restore(@Param("id") Long id, @Param("n") int n);
}
