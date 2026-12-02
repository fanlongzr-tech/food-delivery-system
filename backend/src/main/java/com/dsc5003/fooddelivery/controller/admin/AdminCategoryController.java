package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.CategoryRequest;
import com.dsc5003.fooddelivery.model.entity.Category;
import com.dsc5003.fooddelivery.service.CategoryAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/categories")
@Tag(name = "Admin categories")
public class AdminCategoryController {

    private final CategoryAdminService categoryAdminService;

    public AdminCategoryController(CategoryAdminService categoryAdminService) {
        this.categoryAdminService = categoryAdminService;
    }

    @GetMapping
    @Operation(summary = "List categories, optionally filtered by type")
    public Result<List<Category>> list(@RequestParam(required = false) Integer type) {
        return Result.ok(categoryAdminService.list(type));
    }

    @PostMapping
    @Operation(summary = "Create a category")
    public Result<Category> create(@Valid @RequestBody CategoryRequest request) {
        return Result.ok(categoryAdminService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a category")
    public Result<Category> update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return Result.ok(categoryAdminService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an empty category")
    public Result<Void> delete(@PathVariable Long id) {
        categoryAdminService.delete(id);
        return Result.ok();
    }
}
