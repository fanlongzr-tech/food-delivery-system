package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.CategoryMapper;
import com.dsc5003.fooddelivery.mapper.DishMapper;
import com.dsc5003.fooddelivery.mapper.SetmealDishMapper;
import com.dsc5003.fooddelivery.model.dto.DishRequest;
import com.dsc5003.fooddelivery.model.entity.Category;
import com.dsc5003.fooddelivery.model.entity.Dish;
import com.dsc5003.fooddelivery.model.entity.Setmeal;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DishAdminService {

    private final DishMapper dishMapper;
    private final CategoryMapper categoryMapper;
    private final SetmealDishMapper setmealDishMapper;

    public DishAdminService(DishMapper dishMapper, CategoryMapper categoryMapper,
                            SetmealDishMapper setmealDishMapper) {
        this.dishMapper = dishMapper;
        this.categoryMapper = categoryMapper;
        this.setmealDishMapper = setmealDishMapper;
    }

    public List<Dish> list(String keyword, Long categoryId) {
        String search = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return dishMapper.selectAdminList(search, categoryId);
    }

    public Dish get(Long id) {
        Dish dish = dishMapper.selectById(id);
        if (dish == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Dish not found");
        }
        return dish;
    }

    public Dish create(DishRequest request) {
        validateCategory(request.categoryId());
        Dish dish = new Dish();
        apply(dish, request);
        dishMapper.insert(dish);
        return dishMapper.selectById(dish.getId());
    }

    public Dish update(Long id, DishRequest request) {
        Dish existing = get(id);
        validateCategory(request.categoryId());
        apply(existing, request);
        existing.setId(id);
        dishMapper.update(existing);
        return dishMapper.selectById(id);
    }

    public Dish updateStatus(Long id, int status) {
        validateStatus(status);
        get(id);
        dishMapper.updateStatus(id, status);
        return dishMapper.selectById(id);
    }

    /**
     * Q6: active setmeals that reference this dish, shown before off-sale or delete.
     */
    public List<Setmeal> setmealsUsingDish(Long id) {
        get(id);
        return setmealDishMapper.selectActiveSetmealsByDish(id);
    }

    public void delete(Long id) {
        get(id);
        if (dishMapper.countOrderDetails(id) > 0) {
            throw new BusinessException(ErrorCode.INVALID_STATE,
                    "This dish is referenced by historical orders and cannot be deleted");
        }
        if (dishMapper.countSetmealReferences(id) > 0) {
            throw new BusinessException(ErrorCode.INVALID_STATE,
                    "This dish is used by a setmeal and cannot be deleted");
        }
        dishMapper.deleteById(id);
    }

    private void apply(Dish dish, DishRequest request) {
        dish.setName(request.name().trim());
        dish.setCategoryId(request.categoryId());
        dish.setPrice(request.price());
        dish.setImage(request.image() == null ? "" : request.image());
        dish.setDescription(request.description() == null ? "" : request.description());
        int status = request.status() == null ? 1 : request.status();
        validateStatus(status);
        dish.setStatus(status);
        dish.setStock(request.stock() == null ? 100 : request.stock());
        dish.setSort(request.sort() == null ? 0 : request.sort());
    }

    private void validateCategory(Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Category not found");
        }
        if (!Integer.valueOf(1).equals(category.getType())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Dish category must be type 1");
        }
    }

    private void validateStatus(int status) {
        if (status != 0 && status != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Status must be 0 or 1");
        }
    }
}
