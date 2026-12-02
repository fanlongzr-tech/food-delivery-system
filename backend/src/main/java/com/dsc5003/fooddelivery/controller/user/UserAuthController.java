package com.dsc5003.fooddelivery.controller.user;

import com.dsc5003.fooddelivery.auth.LoginContext;
import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.UserLoginRequest;
import com.dsc5003.fooddelivery.model.vo.UserLoginVO;
import com.dsc5003.fooddelivery.model.vo.UserVO;
import com.dsc5003.fooddelivery.service.UserAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@Tag(name = "Customer auth")
public class UserAuthController {

    private final UserAuthService userAuthService;

    public UserAuthController(UserAuthService userAuthService) {
        this.userAuthService = userAuthService;
    }

    @PostMapping("/login")
    @Operation(summary = "Simulated customer login by userId or phone")
    public Result<UserLoginVO> login(@RequestBody(required = false) UserLoginRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Request body is required");
        }
        return Result.ok(userAuthService.login(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Current customer profile")
    public Result<UserVO> me() {
        return Result.ok(userAuthService.me(LoginContext.userId()));
    }
}
