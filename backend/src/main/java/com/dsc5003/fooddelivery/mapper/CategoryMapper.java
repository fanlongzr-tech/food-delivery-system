package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.Category;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CategoryMapper {

    /**
     * Q1: bound index idx_category_type_status_sort (type, status, sort).
     */
    @Select("SELECT id, type, name, sort, status FROM category "
            + "WHERE type = #{type} AND status = 1 ORDER BY sort ASC")
    List<Category> selectActiveByType(@Param("type") int type);
}
