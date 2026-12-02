package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.SetmealRequest;
import com.dsc5003.fooddelivery.model.vo.AdminSetmealVO;
import com.dsc5003.fooddelivery.model.vo.SetmealDetailVO;
import com.dsc5003.fooddelivery.service.SetmealAdminService;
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
@RequestMapping("/api/admin/setmeals")
@Tag(name = "Admin setmeals")
public class AdminSetmealController {

    private final SetmealAdminService setmealAdminService;

    public AdminSetmealController(SetmealAdminService setmealAdminService) {
        this.setmealAdminService = setmealAdminService;
    }

    @GetMapping
    public Result<List<AdminSetmealVO>> list(@RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) Long categoryId) {
        return Result.ok(setmealAdminService.list(keyword, categoryId));
    }

    @GetMapping("/{id}")
    public Result<SetmealDetailVO> get(@PathVariable Long id) {
        return Result.ok(setmealAdminService.get(id));
    }

    @PostMapping
    @Operation(summary = "Create a setmeal and its composition")
    public Result<SetmealDetailVO> create(@Valid @RequestBody SetmealRequest request) {
        return Result.ok(setmealAdminService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a setmeal and replace its composition")
    public Result<SetmealDetailVO> update(@PathVariable Long id,
                                          @Valid @RequestBody SetmealRequest request) {
        return Result.ok(setmealAdminService.update(id, request));
    }

    @PutMapping("/{id}/status")
    public Result<AdminSetmealVO> updateStatus(@PathVariable Long id, @RequestParam int status) {
        return Result.ok(setmealAdminService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        setmealAdminService.delete(id);
        return Result.ok();
    }
}
