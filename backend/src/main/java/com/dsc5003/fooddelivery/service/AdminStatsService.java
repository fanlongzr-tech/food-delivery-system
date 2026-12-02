package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.mapper.OrderMapper;
import com.dsc5003.fooddelivery.mapper.SalesMapper;
import com.dsc5003.fooddelivery.model.vo.DashboardVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class AdminStatsService {

    private final OrderMapper orderMapper;
    private final SalesMapper salesMapper;

    public AdminStatsService(OrderMapper orderMapper, SalesMapper salesMapper) {
        this.orderMapper = orderMapper;
        this.salesMapper = salesMapper;
    }

    public DashboardVO dashboard() {
        var start = LocalDate.now().atStartOfDay();
        long todayOrders = orderMapper.countToday(start);
        BigDecimal todayRevenue = orderMapper.revenueToday(start);
        long pendingOrders = orderMapper.countPending();
        return new DashboardVO(todayOrders, todayRevenue, pendingOrders);
    }

    /**
     * Runs the pre-aggregation upsert from sql/02 Part 3. Idempotent.
     */
    public int refreshSalesSummary() {
        return salesMapper.refreshSummary();
    }
}
