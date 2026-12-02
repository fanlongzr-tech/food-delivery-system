package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.vo.DashboardVO;
import com.dsc5003.fooddelivery.service.AdminStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin dashboard")
public class AdminDashboardController {

    private final AdminStatsService adminStatsService;

    public AdminDashboardController(AdminStatsService adminStatsService) {
        this.adminStatsService = adminStatsService;
    }

    @PostMapping("/stats/dashboard")
    @Operation(summary = "Today orders, revenue and pending queue size")
    public Result<DashboardVO> dashboard() {
        return Result.ok(adminStatsService.dashboard());
    }
}
