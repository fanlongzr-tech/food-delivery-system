package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.vo.DailySalesVO;
import com.dsc5003.fooddelivery.model.vo.DishSalesVO;
import com.dsc5003.fooddelivery.model.vo.ExplainVO;
import com.dsc5003.fooddelivery.service.AdminStatsService;
import com.dsc5003.fooddelivery.service.SalesAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/sales")
@Tag(name = "Admin sales")
public class AdminSalesController {

    private final AdminStatsService adminStatsService;
    private final SalesAdminService salesAdminService;

    public AdminSalesController(AdminStatsService adminStatsService, SalesAdminService salesAdminService) {
        this.adminStatsService = adminStatsService;
        this.salesAdminService = salesAdminService;
    }

    @PostMapping("/refresh")
    @Operation(summary = "Run the daily_sales_summary upsert from sql/02 Part 3")
    public Result<Integer> refresh() {
        return Result.ok(adminStatsService.refreshSalesSummary());
    }

    @GetMapping("/dish/{dishId}")
    @Operation(summary = "Q14 - lifetime units and revenue for one dish")
    public Result<DishSalesVO> dishSales(@PathVariable Long dishId) {
        return Result.ok(salesAdminService.dishSales(dishId));
    }

    @GetMapping("/daily")
    @Operation(summary = "Q15a/Q15b - daily sales, live JOIN or pre-aggregated")
    public Result<List<DailySalesVO>> daily(
            @RequestParam(defaultValue = "live") String source,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return Result.ok(salesAdminService.daily(source, from, to));
    }

    @GetMapping("/explain")
    @Operation(summary = "EXPLAIN plan for Q12, Q14, Q15a or Q15b")
    public Result<ExplainVO> explain(
            @RequestParam String query,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long dishId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return Result.ok(salesAdminService.explain(query, userId, dishId, from, to));
    }
}
