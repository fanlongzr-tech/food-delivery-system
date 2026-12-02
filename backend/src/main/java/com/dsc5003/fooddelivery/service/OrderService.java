package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.checkout.ItemType;
import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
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
    private final TransactionTemplate transactionTemplate;

    public OrderService(OrderMapper orderMapper, OrderDetailMapper orderDetailMapper,
                        DishMapper dishMapper, SetmealMapper setmealMapper,
                        PlatformTransactionManager transactionManager) {
        this.orderMapper = orderMapper;
        this.orderDetailMapper = orderDetailMapper;
        this.dishMapper = dishMapper;
        this.setmealMapper = setmealMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * Simulated payment: status 1 -> 2, pay_status 1, checkout_time now.
     */
    public StatusVO pay(Long userId, Long orderId) {
        if (orderMapper.pay(orderId, userId) == 1) {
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
        return Objects.requireNonNull(transactionTemplate.execute(status -> {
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
        return Objects.requireNonNull(transactionTemplate.execute(status -> {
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
    }

    private StatusVO transition(Long orderId, int from, int to) {
        if (orderMapper.transition(orderId, from, to) == 1) {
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
