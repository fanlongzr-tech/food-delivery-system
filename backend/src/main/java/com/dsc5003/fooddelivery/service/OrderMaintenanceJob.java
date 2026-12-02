package com.dsc5003.fooddelivery.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.orders", name = "auto-cancel-enabled", havingValue = "true",
        matchIfMissing = true)
public class OrderMaintenanceJob {

    private static final Logger log = LoggerFactory.getLogger(OrderMaintenanceJob.class);

    private final OrderService orderService;

    public OrderMaintenanceJob(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelayString = "${app.orders.cancel-unpaid-ms:60000}",
            initialDelayString = "${app.orders.cancel-unpaid-initial-delay-ms:30000}")
    public void cancelUnpaidOrders() {
        int cancelled = orderService.cancelExpired(100);
        if (cancelled > 0) {
            log.info("Auto-cancelled {} unpaid orders", cancelled);
        }
    }
}
