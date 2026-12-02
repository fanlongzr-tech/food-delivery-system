package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.service.AdminStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/sales")
@Tag(name = "Admin sales")
public class AdminSalesController {

    private final AdminStatsService adminStatsService;

    public AdminSalesController(AdminStatsService adminStatsService) {
        this.adminStatsService = adminStatsService;
    }

    @PostMapping("/refresh")
    @Operation(summary = "Run the daily_sales_summary upsert from sql/02 Part 3")
    public Result<Integer> refresh() {
        return Result.ok(adminStatsService.refreshSalesSummary());
    }
}
