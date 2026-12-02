package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.AdminLoginRequest;
import com.dsc5003.fooddelivery.model.vo.AdminLoginVO;
import com.dsc5003.fooddelivery.service.AdminAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin auth")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    public AdminAuthController(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @PostMapping("/employee/login")
    @Operation(summary = "Employee login (seed account admin / 123456)")
    public Result<AdminLoginVO> login(@Valid @RequestBody AdminLoginRequest request) {
        return Result.ok(adminAuthService.login(request));
    }
}
