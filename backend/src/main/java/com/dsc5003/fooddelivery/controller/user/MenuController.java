package com.dsc5003.fooddelivery.controller.user;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.vo.CategoryVO;
import com.dsc5003.fooddelivery.model.vo.DishVO;
import com.dsc5003.fooddelivery.model.vo.FlavorVO;
import com.dsc5003.fooddelivery.model.vo.MenuResponse;
import com.dsc5003.fooddelivery.model.vo.SetmealDetailVO;
import com.dsc5003.fooddelivery.model.vo.SetmealVO;
import com.dsc5003.fooddelivery.service.MenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/user")
@Tag(name = "Customer menu")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping("/menu")
    @Operation(summary = "Full active menu (dishes from v_active_menu + setmeal categories)")
    public Result<MenuResponse> menu() {
        return Result.ok(menuService.menu());
    }

    @GetMapping("/category")
    @Operation(summary = "Q1 - active dish categories")
    public Result<List<CategoryVO>> categories() {
        return Result.ok(menuService.categories());
    }

    @GetMapping("/dish")
    @Operation(summary = "Q2 - on-sale dishes in a category")
    public Result<List<DishVO>> dishes(@RequestParam Long categoryId) {
        return Result.ok(menuService.dishes(categoryId));
    }

    @GetMapping("/dish/{id}/flavors")
    @Operation(summary = "Q4 - flavor dimensions for a dish")
    public Result<List<FlavorVO>> flavors(@PathVariable Long id) {
        return Result.ok(menuService.flavors(id));
    }

    @GetMapping("/setmeal")
    @Operation(summary = "Q5 - on-sale setmeals in a category")
    public Result<List<SetmealVO>> setmeals(@RequestParam Long categoryId) {
        return Result.ok(menuService.setmeals(categoryId));
    }

    @GetMapping("/setmeal/{id}")
    @Operation(summary = "Setmeal composition")
    public Result<SetmealDetailVO> setmeal(@PathVariable Long id) {
        return Result.ok(menuService.setmealDetail(id));
    }
}
