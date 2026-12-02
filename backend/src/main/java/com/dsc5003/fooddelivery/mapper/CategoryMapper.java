package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.Category;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface CategoryMapper {

    /**
     * Q1: bound index idx_category_type_status_sort (type, status, sort).
     */
    @Select("SELECT id, type, name, sort, status FROM category "
            + "WHERE type = #{type} AND status = 1 ORDER BY sort ASC")
    List<Category> selectActiveByType(@Param("type") int type);

    @Select("<script>"
            + "SELECT id, type, name, sort, status FROM category WHERE 1 = 1 "
            + "<if test='type != null'> AND type = #{type}</if>"
            + " ORDER BY type, sort, id"
            + "</script>")
    List<Category> selectAll(@Param("type") Integer type);

    @Select("SELECT id, type, name, sort, status FROM category WHERE id = #{id}")
    Category selectById(@Param("id") Long id);

    @Insert("INSERT INTO category (type, name, sort, status) VALUES (#{type}, #{name}, #{sort}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Category category);

    @Update("UPDATE category SET type = #{type}, name = #{name}, sort = #{sort}, status = #{status} "
            + "WHERE id = #{id}")
    int update(Category category);

    @Delete("DELETE FROM category WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM dish WHERE category_id = #{id}")
    int countDishes(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM setmeal WHERE category_id = #{id}")
    int countSetmeals(@Param("id") Long id);
}
