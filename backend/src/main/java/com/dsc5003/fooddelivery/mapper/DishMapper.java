package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.Dish;
import com.dsc5003.fooddelivery.model.vo.MenuRow;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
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
     * naive strategy only: snapshot read followed by an absolute-value write (the intentional bug).
     */
    @Select("SELECT stock FROM dish WHERE id = #{id}")
    Integer selectStock(@Param("id") Long id);

    @Update("UPDATE dish SET stock = #{newStock} WHERE id = #{id}")
    int updateStockAbsolute(@Param("id") Long id, @Param("newStock") int newStock);

    @Update("UPDATE dish SET stock = stock - #{n} WHERE id = #{id}")
    int deductLocked(@Param("id") Long id, @Param("n") int n);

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

    /**
     * Q3: prefix search on uk_dish_name; optional category filter for the admin table.
     */
    @Select("<script>"
            + "SELECT id, name, category_id, price, image, description, status, stock, sort "
            + "FROM dish WHERE 1 = 1 "
            + "<if test='keyword != null and keyword != \"\"'> AND name LIKE CONCAT(#{keyword}, '%')</if>"
            + "<if test='categoryId != null'> AND category_id = #{categoryId}</if>"
            + " ORDER BY category_id, sort, id"
            + "</script>")
    List<Dish> selectAdminList(@Param("keyword") String keyword, @Param("categoryId") Long categoryId);

    @Insert("INSERT INTO dish (name, category_id, price, image, description, status, stock, sort) "
            + "VALUES (#{name}, #{categoryId}, #{price}, #{image}, #{description}, #{status}, #{stock}, #{sort})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Dish dish);

    @Update("UPDATE dish SET name = #{name}, category_id = #{categoryId}, price = #{price}, "
            + "image = #{image}, description = #{description}, status = #{status}, stock = #{stock}, "
            + "sort = #{sort} WHERE id = #{id}")
    int update(Dish dish);

    @Update("UPDATE dish SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") int status);

    @Delete("DELETE FROM dish WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM order_detail WHERE dish_id = #{id}")
    int countOrderDetails(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM setmeal_dish WHERE dish_id = #{id}")
    int countSetmealReferences(@Param("id") Long id);
}
