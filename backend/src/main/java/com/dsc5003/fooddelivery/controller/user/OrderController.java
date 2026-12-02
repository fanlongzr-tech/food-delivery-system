package com.dsc5003.fooddelivery.controller.user;

import com.dsc5003.fooddelivery.auth.LoginContext;
import com.dsc5003.fooddelivery.common.PageResult;
import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.CancelRequest;
import com.dsc5003.fooddelivery.model.vo.OrderDetailVO;
import com.dsc5003.fooddelivery.model.vo.OrderSummaryVO;
import com.dsc5003.fooddelivery.model.vo.StatusVO;
import com.dsc5003.fooddelivery.model.vo.UserStatsVO;
import com.dsc5003.fooddelivery.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/orders")
@Tag(name = "Customer orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    @Operation(summary = "Q10a/Q10b - order history (offset or keyset)")
    public Result<?> list(@RequestParam(defaultValue = "offset") String mode,
                          @RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "10") int size,
                          @RequestParam(required = false) String cursor,
                          @RequestParam(required = false) Integer status) {
        Long userId = LoginContext.userId();
        if ("keyset".equalsIgnoreCase(mode)) {
            return Result.ok(orderService.listForUserKeyset(userId, status, cursor, size));
        }
        PageResult<OrderSummaryVO> offset = orderService.listForUser(userId, page, size);
        return Result.ok(offset);
    }

    @GetMapping("/stats")
    @Operation(summary = "Q12 - completed order count and lifetime spend")
    public Result<UserStatsVO> stats() {
        return Result.ok(orderService.userStats(LoginContext.userId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Q13 - order receipt with line items")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detailForUser(LoginContext.userId(), id));
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Simulated payment, status 1 -> 2")
    public Result<StatusVO> pay(@PathVariable Long id) {
        return Result.ok(orderService.pay(LoginContext.userId(), id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Customer cancel from Pending or ToAccept, restoring stock once")
    public Result<StatusVO> cancel(@PathVariable Long id,
                                   @Valid @RequestBody(required = false) CancelRequest request) {
        String reason = request == null ? null : request.reason();
        return Result.ok(orderService.cancelByUser(LoginContext.userId(), id, reason));
    }
}
