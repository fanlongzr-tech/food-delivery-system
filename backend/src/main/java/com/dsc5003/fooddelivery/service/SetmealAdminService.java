package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.CategoryMapper;
import com.dsc5003.fooddelivery.mapper.DishMapper;
import com.dsc5003.fooddelivery.mapper.SetmealDishMapper;
import com.dsc5003.fooddelivery.mapper.SetmealMapper;
import com.dsc5003.fooddelivery.model.dto.SetmealDishRequest;
import com.dsc5003.fooddelivery.model.dto.SetmealRequest;
import com.dsc5003.fooddelivery.model.entity.Category;
import com.dsc5003.fooddelivery.model.entity.Dish;
import com.dsc5003.fooddelivery.model.entity.Setmeal;
import com.dsc5003.fooddelivery.model.entity.SetmealDish;
import com.dsc5003.fooddelivery.model.vo.AdminSetmealVO;
import com.dsc5003.fooddelivery.model.vo.SetmealDetailVO;
import com.dsc5003.fooddelivery.model.vo.SetmealItemVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class SetmealAdminService {

    private final SetmealMapper setmealMapper;
    private final SetmealDishMapper setmealDishMapper;
    private final DishMapper dishMapper;
    private final CategoryMapper categoryMapper;
    private final TransactionTemplate transactionTemplate;

    public SetmealAdminService(SetmealMapper setmealMapper, SetmealDishMapper setmealDishMapper,
                               DishMapper dishMapper, CategoryMapper categoryMapper,
                               PlatformTransactionManager transactionManager) {
        this.setmealMapper = setmealMapper;
        this.setmealDishMapper = setmealDishMapper;
        this.dishMapper = dishMapper;
        this.categoryMapper = categoryMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public List<AdminSetmealVO> list(String keyword, Long categoryId) {
        String search = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return setmealMapper.selectAdminList(search, categoryId).stream().map(this::toVo).toList();
    }

    public SetmealDetailVO get(Long id) {
        Setmeal setmeal = setmealMapper.selectById(id);
        if (setmeal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Setmeal not found");
        }
        List<SetmealItemVO> items = setmealDishMapper.selectBySetmealId(id).stream()
                .map(item -> new SetmealItemVO(item.getDishId(), item.getName(), item.getPrice(),
                        item.getCopies(), item.getImage()))
                .toList();
        return new SetmealDetailVO(setmeal.getId(), setmeal.getName(), setmeal.getPrice(),
                setmeal.getStock(), setmeal.getImage(), setmeal.getDescription(), items);
    }

    public SetmealDetailVO create(SetmealRequest request) {
        validateCategory(request.categoryId());
        List<SetmealDish> composition = buildComposition(request);
        Setmeal setmeal = new Setmeal();
        apply(setmeal, request);
        transactionTemplate.executeWithoutResult(status -> {
            setmealMapper.insert(setmeal);
            replaceComposition(setmeal.getId(), composition);
        });
        return get(setmeal.getId());
    }

    public SetmealDetailVO update(Long id, SetmealRequest request) {
        Setmeal existing = setmealMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Setmeal not found");
        }
        validateCategory(request.categoryId());
        List<SetmealDish> composition = buildComposition(request);
        apply(existing, request);
        existing.setId(id);
        transactionTemplate.executeWithoutResult(status -> {
            setmealMapper.update(existing);
            setmealDishMapper.deleteBySetmealId(id);
            replaceComposition(id, composition);
        });
        return get(id);
    }

    public AdminSetmealVO updateStatus(Long id, int status) {
        validateStatus(status);
        if (setmealMapper.selectById(id) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Setmeal not found");
        }
        setmealMapper.updateStatus(id, status);
        return toVo(setmealMapper.selectById(id));
    }

    public void delete(Long id) {
        if (setmealMapper.selectById(id) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Setmeal not found");
        }
        if (setmealMapper.countOrderDetails(id) > 0) {
            throw new BusinessException(ErrorCode.INVALID_STATE,
                    "This setmeal is referenced by historical orders and cannot be deleted");
        }
        setmealMapper.deleteById(id);
    }

    private void apply(Setmeal setmeal, SetmealRequest request) {
        setmeal.setCategoryId(request.categoryId());
        setmeal.setName(request.name().trim());
        setmeal.setPrice(request.price());
        int status = request.status() == null ? 1 : request.status();
        validateStatus(status);
        setmeal.setStatus(status);
        setmeal.setStock(request.stock() == null ? 100 : request.stock());
        setmeal.setDescription(request.description() == null ? "" : request.description());
        setmeal.setImage(request.image() == null ? "" : request.image());
    }

    private List<SetmealDish> buildComposition(SetmealRequest request) {
        if (request.dishes() == null || request.dishes().isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "A setmeal must contain at least one dish");
        }
        List<SetmealDish> items = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (SetmealDishRequest item : request.dishes()) {
            if (!seen.add(item.dishId())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "Duplicate dish in setmeal: " + item.dishId());
            }
            Dish dish = dishMapper.selectById(item.dishId());
            if (dish == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "Dish not found: " + item.dishId());
            }
            SetmealDish row = new SetmealDish();
            row.setDishId(dish.getId());
            row.setName(dish.getName());
            row.setPrice(dish.getPrice());
            row.setCopies(item.copies());
            items.add(row);
        }
        return items;
    }

    private void replaceComposition(Long setmealId, List<SetmealDish> items) {
        for (SetmealDish item : items) {
            item.setSetmealId(setmealId);
            setmealDishMapper.insert(item);
        }
    }

    private void validateCategory(Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Category not found");
        }
        if (!Integer.valueOf(2).equals(category.getType())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Setmeal category must be type 2");
        }
    }

    private void validateStatus(int status) {
        if (status != 0 && status != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Status must be 0 or 1");
        }
    }

    private AdminSetmealVO toVo(Setmeal setmeal) {
        return new AdminSetmealVO(setmeal.getId(), setmeal.getCategoryId(), setmeal.getName(),
                setmeal.getPrice(), setmeal.getStatus(), setmeal.getStock(), setmeal.getDescription(),
                setmeal.getImage());
    }
}
