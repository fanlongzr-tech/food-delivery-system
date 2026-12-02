package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.CategoryMapper;
import com.dsc5003.fooddelivery.mapper.DishFlavorMapper;
import com.dsc5003.fooddelivery.mapper.DishMapper;
import com.dsc5003.fooddelivery.mapper.SetmealDishMapper;
import com.dsc5003.fooddelivery.mapper.SetmealMapper;
import com.dsc5003.fooddelivery.model.entity.Category;
import com.dsc5003.fooddelivery.model.entity.Dish;
import com.dsc5003.fooddelivery.model.entity.DishFlavor;
import com.dsc5003.fooddelivery.model.entity.Setmeal;
import com.dsc5003.fooddelivery.model.entity.SetmealDish;
import com.dsc5003.fooddelivery.model.vo.CategoryVO;
import com.dsc5003.fooddelivery.model.vo.DishVO;
import com.dsc5003.fooddelivery.model.vo.FlavorVO;
import com.dsc5003.fooddelivery.model.vo.MenuCategoryVO;
import com.dsc5003.fooddelivery.model.vo.MenuResponse;
import com.dsc5003.fooddelivery.model.vo.MenuRow;
import com.dsc5003.fooddelivery.model.vo.SetmealDetailVO;
import com.dsc5003.fooddelivery.model.vo.SetmealItemVO;
import com.dsc5003.fooddelivery.model.vo.SetmealVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MenuService {

    private final CategoryMapper categoryMapper;
    private final DishMapper dishMapper;
    private final DishFlavorMapper dishFlavorMapper;
    private final SetmealMapper setmealMapper;
    private final SetmealDishMapper setmealDishMapper;

    public MenuService(CategoryMapper categoryMapper, DishMapper dishMapper,
                       DishFlavorMapper dishFlavorMapper, SetmealMapper setmealMapper,
                       SetmealDishMapper setmealDishMapper) {
        this.categoryMapper = categoryMapper;
        this.dishMapper = dishMapper;
        this.dishFlavorMapper = dishFlavorMapper;
        this.setmealMapper = setmealMapper;
        this.setmealDishMapper = setmealDishMapper;
    }

    /**
     * One call for the whole active menu: on-sale dishes from v_active_menu plus active setmeals.
     */
    public MenuResponse menu() {
        List<Category> dishCategories = categoryMapper.selectActiveByType(1);
        List<MenuRow> rows = dishMapper.selectMenuView();

        Map<Long, List<DishVO>> dishesByCategory = new LinkedHashMap<>();
        for (MenuRow row : rows) {
            dishesByCategory.computeIfAbsent(row.getCategoryId(), id -> new ArrayList<>())
                    .add(new DishVO(row.getDishId(), row.getDishName(), row.getPrice(), row.getStock(),
                            row.getImage(), row.getDescription()));
        }

        List<MenuCategoryVO> categories = new ArrayList<>();
        for (Category category : dishCategories) {
            categories.add(new MenuCategoryVO(category.getId(), category.getName(), category.getSort(), 1,
                    dishesByCategory.getOrDefault(category.getId(), List.of()), List.of()));
        }

        List<Category> setmealCategories = categoryMapper.selectActiveByType(2);
        for (Category category : setmealCategories) {
            List<SetmealVO> setmeals = setmealMapper.selectOnSaleByCategory(category.getId()).stream()
                    .map(this::toSetmealVo)
                    .toList();
            categories.add(new MenuCategoryVO(category.getId(), category.getName(), category.getSort(), 2,
                    List.of(), setmeals));
        }
        return new MenuResponse(categories);
    }

    /**
     * Q1: active dish categories.
     */
    public List<CategoryVO> categories() {
        return categoryMapper.selectActiveByType(1).stream()
                .map(category -> new CategoryVO(category.getId(), category.getName(), category.getSort()))
                .toList();
    }

    /**
     * Q2.
     */
    public List<DishVO> dishes(Long categoryId) {
        return dishMapper.selectOnSaleByCategory(categoryId).stream()
                .map(dish -> new DishVO(dish.getId(), dish.getName(), dish.getPrice(), dish.getStock(),
                        dish.getImage(), dish.getDescription()))
                .toList();
    }

    /**
     * Q4. Values stay as raw JSON strings from the seed data; the frontend parses them for pickers.
     */
    public List<FlavorVO> flavors(Long dishId) {
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Dish not found");
        }
        List<DishFlavor> flavors = dishFlavorMapper.selectByDishId(dishId);
        return flavors.stream().map(f -> new FlavorVO(f.getId(), f.getName(), f.getValue())).toList();
    }

    /**
     * Q5.
     */
    public List<SetmealVO> setmeals(Long categoryId) {
        return setmealMapper.selectOnSaleByCategory(categoryId).stream().map(this::toSetmealVo).toList();
    }

    public SetmealDetailVO setmealDetail(Long setmealId) {
        Setmeal setmeal = setmealMapper.selectById(setmealId);
        if (setmeal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Setmeal not found");
        }
        List<SetmealItemVO> items = setmealDishMapper.selectBySetmealId(setmealId).stream()
                .map(this::toSetmealItemVo)
                .toList();
        return new SetmealDetailVO(setmeal.getId(), setmeal.getName(), setmeal.getPrice(), setmeal.getStock(),
                setmeal.getImage(), setmeal.getDescription(), items);
    }

    private SetmealVO toSetmealVo(Setmeal setmeal) {
        return new SetmealVO(setmeal.getId(), setmeal.getName(), setmeal.getPrice(), setmeal.getStock(),
                setmeal.getImage(), setmeal.getDescription());
    }

    private SetmealItemVO toSetmealItemVo(SetmealDish item) {
        return new SetmealItemVO(item.getDishId(), item.getName(), item.getPrice(), item.getCopies(),
                item.getImage());
    }
}
