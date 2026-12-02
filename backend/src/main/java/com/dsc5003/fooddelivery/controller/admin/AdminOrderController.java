package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.RejectRequest;
import com.dsc5003.fooddelivery.model.vo.OrderDetailVO;
import com.dsc5003.fooddelivery.model.vo.OrderSummaryVO;
import com.dsc5003.fooddelivery.model.vo.StatusVO;
import com.dsc5003.fooddelivery.service.OrderEventPublisher;
import com.dsc5003.fooddelivery.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/admin/orders")
@Tag(name = "Admin orders")
public class AdminOrderController {

    private final OrderService orderService;
    private final OrderEventPublisher eventPublisher;

    public AdminOrderController(OrderService orderService, OrderEventPublisher eventPublisher) {
        this.orderService = orderService;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "SSE stream: reload the board when an order changes")
    public SseEmitter stream() {
        return eventPublisher.subscribe();
    }

    @GetMapping
    @Operation(summary = "Q11 - kitchen board by status and time window")
    public Result<List<OrderSummaryVO>> board(
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "50") int size) {
        return Result.ok(orderService.listForAdmin(status, from, to, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Admin order detail with customer snapshot and line items")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detailForAdmin(id));
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "Accept order, status 2 -> 3")
    public Result<StatusVO> accept(@PathVariable Long id) {
        return Result.ok(orderService.accept(id));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject order, status 2 -> 6, restore stock and refund")
    public Result<StatusVO> reject(@PathVariable Long id, @Valid @RequestBody RejectRequest request) {
        return Result.ok(orderService.reject(id, request.reason()));
    }

    @PostMapping("/{id}/deliver")
    @Operation(summary = "Mark out for delivery, status 3 -> 4")
    public Result<StatusVO> deliver(@PathVariable Long id) {
        return Result.ok(orderService.deliver(id));
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "Complete order, status 4 -> 5")
    public Result<StatusVO> complete(@PathVariable Long id) {
        return Result.ok(orderService.complete(id));
    }
}
