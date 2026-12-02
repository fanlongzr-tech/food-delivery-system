package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.DishRequest;
import com.dsc5003.fooddelivery.model.entity.Dish;
import com.dsc5003.fooddelivery.model.entity.Setmeal;
import com.dsc5003.fooddelivery.service.DishAdminService;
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
@RequestMapping("/api/admin/dishes")
@Tag(name = "Admin dishes")
public class AdminDishController {

    private final DishAdminService dishAdminService;

    public AdminDishController(DishAdminService dishAdminService) {
        this.dishAdminService = dishAdminService;
    }

    @GetMapping
    @Operation(summary = "Q3 - list/search dishes by name prefix and category")
    public Result<List<Dish>> list(@RequestParam(required = false) String keyword,
                                   @RequestParam(required = false) Long categoryId) {
        return Result.ok(dishAdminService.list(keyword, categoryId));
    }

    @GetMapping("/{id}")
    public Result<Dish> get(@PathVariable Long id) {
        return Result.ok(dishAdminService.get(id));
    }

    @PostMapping
    public Result<Dish> create(@Valid @RequestBody DishRequest request) {
        return Result.ok(dishAdminService.create(request));
    }

    @PutMapping("/{id}")
    public Result<Dish> update(@PathVariable Long id, @Valid @RequestBody DishRequest request) {
        return Result.ok(dishAdminService.update(id, request));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Take a dish on/off sale")
    public Result<Dish> updateStatus(@PathVariable Long id, @RequestParam int status) {
        return Result.ok(dishAdminService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        dishAdminService.delete(id);
        return Result.ok();
    }

    @GetMapping("/{id}/setmeals")
    @Operation(summary = "Q6 - active setmeals referencing this dish")
    public Result<List<Setmeal>> setmeals(@PathVariable Long id) {
        return Result.ok(dishAdminService.setmealsUsingDish(id));
    }
}
