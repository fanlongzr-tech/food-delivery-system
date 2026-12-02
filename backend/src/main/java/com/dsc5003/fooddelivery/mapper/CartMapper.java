package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.ShoppingCart;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface CartMapper {

    /**
     * Q9: bound index idx_cart_user_dish_setmeal (user_id, dish_id, setmeal_id).
     */
    @Select("SELECT id, name, image, user_id, dish_id, setmeal_id, dish_flavor, number, amount, create_time "
            + "FROM shopping_cart WHERE user_id = #{userId} ORDER BY id")
    List<ShoppingCart> selectByUser(@Param("userId") Long userId);

    /**
     * Q9 for a dish line. setmeal_id IS NULL is part of the leftmost-prefix lookup; writing
     * `setmeal_id = NULL` would never match because NULL = NULL is unknown in SQL.
     */
    @Select("SELECT id, name, image, user_id, dish_id, setmeal_id, dish_flavor, number, amount, create_time "
            + "FROM shopping_cart WHERE user_id = #{userId} AND dish_id = #{dishId} AND setmeal_id IS NULL "
            + "AND ((dish_flavor = #{flavor}) OR (dish_flavor IS NULL AND #{flavor} IS NULL)) LIMIT 1")
    ShoppingCart selectDishLine(@Param("userId") Long userId,
                                @Param("dishId") Long dishId,
                                @Param("flavor") String flavor);

    @Select("SELECT id, name, image, user_id, dish_id, setmeal_id, dish_flavor, number, amount, create_time "
            + "FROM shopping_cart WHERE user_id = #{userId} AND setmeal_id = #{setmealId} AND dish_id IS NULL "
            + "LIMIT 1")
    ShoppingCart selectSetmealLine(@Param("userId") Long userId, @Param("setmealId") Long setmealId);

    @Select("SELECT id, name, image, user_id, dish_id, setmeal_id, dish_flavor, number, amount, create_time "
            + "FROM shopping_cart WHERE id = #{id} AND user_id = #{userId}")
    ShoppingCart selectByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);

    @Insert("INSERT INTO shopping_cart (name, image, user_id, dish_id, setmeal_id, dish_flavor, number, amount) "
            + "VALUES (#{name}, #{image}, #{userId}, #{dishId}, #{setmealId}, #{dishFlavor}, #{number}, #{amount})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ShoppingCart cart);

    @Update("UPDATE shopping_cart SET number = #{number}, amount = #{amount} WHERE id = #{id} AND user_id = #{userId}")
    int updateNumberAndAmount(@Param("id") Long id, @Param("userId") Long userId,
                              @Param("number") int number, @Param("amount") BigDecimal amount);

    @Update("UPDATE shopping_cart SET number = #{number} WHERE id = #{id} AND user_id = #{userId}")
    int updateNumber(@Param("id") Long id, @Param("userId") Long userId, @Param("number") int number);

    @Delete("DELETE FROM shopping_cart WHERE id = #{id} AND user_id = #{userId}")
    int deleteByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);

    @Delete("DELETE FROM shopping_cart WHERE user_id = #{userId}")
    int deleteByUser(@Param("userId") Long userId);
}
