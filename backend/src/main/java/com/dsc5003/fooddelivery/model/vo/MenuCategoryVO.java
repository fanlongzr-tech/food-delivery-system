package com.dsc5003.fooddelivery.model.vo;

import java.util.List;

public record MenuCategoryVO(Long id, String name, Integer sort, Integer type,
                             List<DishVO> dishes, List<SetmealVO> setmeals) {
}
