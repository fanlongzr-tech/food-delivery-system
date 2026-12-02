package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.checkout.ItemType;
import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.CursorCodec;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.common.KeysetPage;
import com.dsc5003.fooddelivery.common.PageResult;
import com.dsc5003.fooddelivery.mapper.DishMapper;
import com.dsc5003.fooddelivery.mapper.OrderDetailMapper;
import com.dsc5003.fooddelivery.mapper.OrderMapper;
import com.dsc5003.fooddelivery.mapper.SetmealMapper;
import com.dsc5003.fooddelivery.model.entity.OrderDetail;
import com.dsc5003.fooddelivery.model.entity.Orders;
import com.dsc5003.fooddelivery.model.vo.OrderDetailVO;
import com.dsc5003.fooddelivery.model.vo.OrderItemVO;
import com.dsc5003.fooddelivery.model.vo.OrderSummaryVO;
import com.dsc5003.fooddelivery.model.vo.StatusVO;
import com.dsc5003.fooddelivery.model.vo.UserStatsRow;
import com.dsc5003.fooddelivery.model.vo.UserStatsVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final DishMapper dishMapper;
    private final SetmealMapper setmealMapper;
    private final OrderEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;
    private final int unpaidTimeoutMinutes;

    public OrderService(OrderMapper orderMapper, OrderDetailMapper orderDetailMapper,
                        DishMapper dishMapper, SetmealMapper setmealMapper,
                        OrderEventPublisher eventPublisher,
                        PlatformTransactionManager transactionManager,
                        @Value("${app.orders.unpaid-timeout-minutes:15}") int unpaidTimeoutMinutes) {
        this.orderMapper = orderMapper;
        this.orderDetailMapper = orderDetailMapper;
        this.dishMapper = dishMapper;
        this.setmealMapper = setmealMapper;
        this.eventPublisher = eventPublisher;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.unpaidTimeoutMinutes = unpaidTimeoutMinutes;
    }

    /**
     * Simulated payment: status 1 -> 2, pay_status 1, checkout_time now.
     */
    public StatusVO pay(Long userId, Long orderId) {
        if (orderMapper.pay(orderId, userId) == 1) {
            publishEvent(orderId, 2);
            return new StatusVO(orderId, 2);
        }
        Orders order = orderMapper.selectStatusById(orderId);
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Order not found");
        }
        if (Integer.valueOf(2).equals(order.getStatus()) && Integer.valueOf(1).equals(order.getPayStatus())) {
            return new StatusVO(orderId, 2);
        }
        throw new BusinessException(ErrorCode.INVALID_STATE, "Order cannot be paid in its current state",
                Map.of("currentStatus", order.getStatus()));
    }

    /**
     * Customer cancel from 1 (Pending) or 2 (ToAccept). Stock is restored exactly once because the
     * status flip is the gate (section 5.8.6).
     */
    public StatusVO cancelByUser(Long userId, Long orderId, String reason) {
        StatusVO result = Objects.requireNonNull(transactionTemplate.execute(status -> {
            int updated = orderMapper.cancelByUser(orderId, userId, reason);
            if (updated == 0) {
                Orders order = orderMapper.selectStatusById(orderId);
                if (order == null || !userId.equals(order.getUserId())) {
                    throw new BusinessException(ErrorCode.NOT_FOUND, "Order not found");
                }
                if (Integer.valueOf(6).equals(order.getStatus())) {
                    return new StatusVO(orderId, 6);
                }
                throw new BusinessException(ErrorCode.INVALID_STATE,
                        "Order cannot be cancelled in its current state",
                        Map.of("currentStatus", order.getStatus()));
            }
            restoreStock(orderId);
            return new StatusVO(orderId, 6);
        }));
        publishEvent(orderId, result.status());
        return result;
    }

    public PageResult<OrderSummaryVO> listForUser(Long userId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        long total = orderMapper.countByUser(userId);
        List<OrderSummaryVO> records = orderMapper
                .selectPageOffset(userId, safeSize, (safePage - 1) * safeSize)
                .stream()
                .map(this::toSummary)
                .toList();
        return new PageResult<>(records, total, safePage, safeSize);
    }

    /**
     * Q10b keyset pagination. Fetch size + 1 rows to decide hasMore.
     */
    public KeysetPage<OrderSummaryVO> listForUserKeyset(Long userId, Integer status, String cursor, int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        CursorCodec.Cursor decoded = null;
        if (cursor != null && !cursor.isBlank()) {
            try {
                decoded = CursorCodec.decode(cursor);
            } catch (IllegalArgumentException ex) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "Invalid cursor");
            }
        }
        List<Orders> rows = orderMapper.selectPageKeyset(userId, status,
                decoded == null ? null : decoded.orderTime(),
                decoded == null ? null : decoded.id(),
                safeSize + 1);
        boolean hasMore = rows.size() > safeSize;
        List<Orders> page = hasMore ? rows.subList(0, safeSize) : rows;
        String nextCursor = null;
        if (!page.isEmpty()) {
            Orders last = page.get(page.size() - 1);
            nextCursor = CursorCodec.encode(last.getOrderTime(), last.getId());
        }
        List<OrderSummaryVO> records = page.stream().map(this::toSummary).toList();
        return new KeysetPage<>(records, nextCursor, hasMore);
    }

    /**
     * Q12 lifetime stats from the covering index.
     */
    public UserStatsVO userStats(Long userId) {
        UserStatsRow row = orderMapper.selectUserStats(userId);
        if (row == null) {
            return new UserStatsVO(0, BigDecimal.ZERO.setScale(2));
        }
        return new UserStatsVO(
                row.getCompletedOrders() == null ? 0 : row.getCompletedOrders(),
                row.getTotalSpent() == null ? BigDecimal.ZERO.setScale(2) : row.getTotalSpent());
    }

    /**
     * M1 scheduled cancellation: only unpaid (status 1) orders older than the timeout.
     * The conditional UPDATE is the gate, so stock is restored at most once.
     */
    public int cancelExpired(int limit) {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(unpaidTimeoutMinutes);
        List<Long> expired = orderMapper.selectExpiredUnpaid(cutoff, Math.min(Math.max(limit, 1), 500));
        int cancelled = 0;
        for (Long orderId : expired) {
            Boolean changed = transactionTemplate.execute(status -> {
                if (orderMapper.cancelExpired(orderId, cutoff, "Payment timeout") == 1) {
                    restoreStock(orderId);
                    return true;
                }
                return false;
            });
            if (Boolean.TRUE.equals(changed)) {
                cancelled += 1;
                publishEvent(orderId, 6);
            }
        }
        return cancelled;
    }

    public OrderDetailVO detailForUser(Long userId, Long orderId) {
        Orders order = orderMapper.selectByIdAndUser(orderId, userId);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Order not found");
        }
        return toDetail(order);
    }

    public List<OrderSummaryVO> listForAdmin(Integer status, LocalDateTime from, LocalDateTime to, int size) {
        int safeSize = Math.min(Math.max(size, 1), 200);
        return orderMapper.selectBoard(status, from, to, safeSize).stream().map(this::toSummary).toList();
    }

    public OrderDetailVO detailForAdmin(Long orderId) {
        Orders order = orderMapper.selectAdminDetail(orderId);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Order not found");
        }
        return toDetail(order);
    }

    public StatusVO accept(Long orderId) {
        return transition(orderId, 2, 3);
    }

    public StatusVO deliver(Long orderId) {
        return transition(orderId, 3, 4);
    }

    public StatusVO complete(Long orderId) {
        if (orderMapper.complete(orderId) == 1) {
            publishEvent(orderId, 5);
            return new StatusVO(orderId, 5);
        }
        Orders order = orderMapper.selectStatusById(orderId);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Order not found");
        }
        throw new BusinessException(ErrorCode.INVALID_STATE, "Order cannot be completed in its current state",
                Map.of("currentStatus", order.getStatus()));
    }

    /**
     * Merchant rejection is the 2 -> 6 case of cancellation; the status flip guards the single restore.
     */
    public StatusVO reject(Long orderId, String reason) {
        StatusVO result = Objects.requireNonNull(transactionTemplate.execute(status -> {
            int updated = orderMapper.reject(orderId, reason);
            if (updated == 0) {
                Orders order = orderMapper.selectStatusById(orderId);
                if (order == null) {
                    throw new BusinessException(ErrorCode.NOT_FOUND, "Order not found");
                }
                if (Integer.valueOf(6).equals(order.getStatus())) {
                    return new StatusVO(orderId, 6);
                }
                throw new BusinessException(ErrorCode.INVALID_STATE,
                        "Order cannot be rejected in its current state",
                        Map.of("currentStatus", order.getStatus()));
            }
            restoreStock(orderId);
            return new StatusVO(orderId, 6);
        }));
        publishEvent(orderId, result.status());
        return result;
    }

    private StatusVO transition(Long orderId, int from, int to) {
        if (orderMapper.transition(orderId, from, to) == 1) {
            publishEvent(orderId, to);
            return new StatusVO(orderId, to);
        }
        Orders order = orderMapper.selectStatusById(orderId);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Order not found");
        }
        throw new BusinessException(ErrorCode.INVALID_STATE, "Invalid order state transition",
                Map.of("currentStatus", order.getStatus()));
    }

    /**
     * Restore in the same deterministic order used when deducting: dish id asc, then setmeal id asc.
     * Quantities for the same item (different flavors) are aggregated into one relative update.
     */
    private void restoreStock(Long orderId) {
        Map<String, RestoreLine> lines = new LinkedHashMap<>();
        for (OrderDetail detail : orderDetailMapper.selectByOrderId(orderId)) {
            if (detail.getDishId() != null) {
                mergeLine(lines, ItemType.DISH, detail.getDishId(), detail.getNumber());
            } else if (detail.getSetmealId() != null) {
                mergeLine(lines, ItemType.SETMEAL, detail.getSetmealId(), detail.getNumber());
            }
        }
        lines.values().stream()
                .sorted(Comparator.comparingInt((RestoreLine line) -> line.type() == ItemType.DISH ? 0 : 1)
                        .thenComparing(RestoreLine::id))
                .forEach(line -> {
                    if (line.type() == ItemType.DISH) {
                        dishMapper.restore(line.id(), line.quantity());
                    } else {
                        setmealMapper.restore(line.id(), line.quantity());
                    }
                });
    }

    private void mergeLine(Map<String, RestoreLine> lines, ItemType type, Long id, int quantity) {
        String key = type.key() + ":" + id;
        RestoreLine existing = lines.get(key);
        lines.put(key, new RestoreLine(type, id, (existing == null ? 0 : existing.quantity()) + quantity));
    }

    private void publishEvent(Long orderId, int status) {
        eventPublisher.publish("orders-changed", Map.of("orderId", orderId, "status", status));
    }

    private OrderSummaryVO toSummary(Orders order) {
        return new OrderSummaryVO(order.getId(), order.getNumber(), order.getStatus(), order.getPayStatus(),
                order.getAmount(), order.getOrderTime(), order.getConsignee(), order.getCustomerNickname());
    }

    private OrderDetailVO toDetail(Orders order) {
        List<OrderItemVO> items = new ArrayList<>();
        for (OrderDetail detail : orderDetailMapper.selectByOrderId(order.getId())) {
            BigDecimal subtotal = detail.getAmount().multiply(BigDecimal.valueOf(detail.getNumber()))
                    .setScale(2, RoundingMode.HALF_UP);
            items.add(new OrderItemVO(detail.getId(), detail.getName(), detail.getImage(), detail.getDishId(),
                    detail.getSetmealId(), detail.getDishFlavor(), detail.getNumber(), detail.getAmount(), subtotal));
        }
        return new OrderDetailVO(order.getId(), order.getNumber(), order.getStatus(), order.getPayStatus(),
                order.getAmount(), order.getPackAmount(), order.getRemark(), order.getOrderTime(),
                order.getCheckoutTime(), order.getCancelTime(), order.getCancelReason(),
                order.getRejectionReason(), order.getConsignee(), order.getPhone(), order.getAddress(),
                order.getUserName(), order.getCustomerNickname(), order.getTablewareNumber(),
                order.getTablewareStatus(), items);
    }

    private record RestoreLine(ItemType type, Long id, int quantity) {
    }
}
