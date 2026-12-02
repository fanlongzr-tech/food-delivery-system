package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.CategoryMapper;
import com.dsc5003.fooddelivery.model.dto.CategoryRequest;
import com.dsc5003.fooddelivery.model.entity.Category;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryAdminService {

    private final CategoryMapper categoryMapper;

    public CategoryAdminService(CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    public List<Category> list(Integer type) {
        if (type != null) {
            validateType(type);
        }
        return categoryMapper.selectAll(type);
    }

    public Category create(CategoryRequest request) {
        validateType(request.type());
        Category category = new Category();
        category.setType(request.type());
        category.setName(request.name().trim());
        category.setSort(request.sort() == null ? 0 : request.sort());
        category.setStatus(request.status() == null ? 1 : request.status());
        validateStatus(category.getStatus());
        categoryMapper.insert(category);
        return categoryMapper.selectById(category.getId());
    }

    public Category update(Long id, CategoryRequest request) {
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Category not found");
        }
        validateType(request.type());
        if (!existing.getType().equals(request.type())
                && (categoryMapper.countDishes(id) > 0 || categoryMapper.countSetmeals(id) > 0)) {
            throw new BusinessException(ErrorCode.INVALID_STATE,
                    "Cannot change the type of a category that already has items");
        }
        existing.setType(request.type());
        existing.setName(request.name().trim());
        existing.setSort(request.sort() == null ? 0 : request.sort());
        existing.setStatus(request.status() == null ? existing.getStatus() : request.status());
        validateStatus(existing.getStatus());
        categoryMapper.update(existing);
        return categoryMapper.selectById(id);
    }

    public void delete(Long id) {
        if (categoryMapper.selectById(id) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Category not found");
        }
        if (categoryMapper.countDishes(id) > 0 || categoryMapper.countSetmeals(id) > 0) {
            throw new BusinessException(ErrorCode.INVALID_STATE,
                    "Category still contains dishes or setmeals");
        }
        categoryMapper.deleteById(id);
    }

    private void validateType(int type) {
        if (type != 1 && type != 2) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Category type must be 1 or 2");
        }
    }

    private void validateStatus(int status) {
        if (status != 0 && status != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Status must be 0 or 1");
        }
    }
}
