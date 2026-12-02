package com.dsc5003.fooddelivery.controller.user;

import com.dsc5003.fooddelivery.auth.LoginContext;
import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.CheckoutRequest;
import com.dsc5003.fooddelivery.model.vo.CheckoutResultVO;
import com.dsc5003.fooddelivery.service.CheckoutService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@Tag(name = "Customer checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping("/checkout")
    @Operation(summary = "Checkout: stock deduction with Idempotency-Key and optional experiment headers")
    public Result<CheckoutResultVO> checkout(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(value = "X-Stock-Strategy", required = false) String stockStrategy,
            @RequestHeader(value = "X-Isolation-Level", required = false) String isolationLevel,
            @Valid @RequestBody(required = false) CheckoutRequest request) {
        CheckoutRequest safeRequest = request == null
                ? new CheckoutRequest(null, null, 0, 1)
                : request;
        return Result.ok(checkoutService.checkout(LoginContext.userId(), safeRequest, idempotencyKey,
                stockStrategy, isolationLevel));
    }
}
