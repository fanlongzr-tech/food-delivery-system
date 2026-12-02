package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.Setmeal;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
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

    @Select("SELECT stock FROM setmeal WHERE id = #{id}")
    Integer selectStock(@Param("id") Long id);

    @Update("UPDATE setmeal SET stock = #{newStock} WHERE id = #{id}")
    int updateStockAbsolute(@Param("id") Long id, @Param("newStock") int newStock);

    @Update("UPDATE setmeal SET stock = stock - #{n} WHERE id = #{id}")
    int deductLocked(@Param("id") Long id, @Param("n") int n);

    @Update("UPDATE setmeal SET stock = stock - #{n} WHERE id = #{id} AND stock >= #{n}")
    int deductAtomic(@Param("id") Long id, @Param("n") int n);

    @Update("UPDATE setmeal SET stock = stock + #{n} WHERE id = #{id}")
    int restore(@Param("id") Long id, @Param("n") int n);

    @Select("<script>"
            + "SELECT id, category_id, name, price, status, stock, description, image "
            + "FROM setmeal WHERE 1 = 1 "
            + "<if test='keyword != null and keyword != \"\"'> AND name LIKE CONCAT(#{keyword}, '%')</if>"
            + "<if test='categoryId != null'> AND category_id = #{categoryId}</if>"
            + " ORDER BY category_id, id"
            + "</script>")
    List<Setmeal> selectAdminList(@Param("keyword") String keyword, @Param("categoryId") Long categoryId);

    @Insert("INSERT INTO setmeal (category_id, name, price, status, stock, description, image) "
            + "VALUES (#{categoryId}, #{name}, #{price}, #{status}, #{stock}, #{description}, #{image})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Setmeal setmeal);

    @Update("UPDATE setmeal SET category_id = #{categoryId}, name = #{name}, price = #{price}, "
            + "status = #{status}, stock = #{stock}, description = #{description}, image = #{image} "
            + "WHERE id = #{id}")
    int update(Setmeal setmeal);

    @Update("UPDATE setmeal SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") int status);

    @Delete("DELETE FROM setmeal WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM order_detail WHERE setmeal_id = #{id}")
    int countOrderDetails(@Param("id") Long id);
}
