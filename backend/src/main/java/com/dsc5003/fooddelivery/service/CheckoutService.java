package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.checkout.CheckoutItem;
import com.dsc5003.fooddelivery.checkout.InsufficientStockException;
import com.dsc5003.fooddelivery.checkout.ItemType;
import com.dsc5003.fooddelivery.checkout.OrderNumbers;
import com.dsc5003.fooddelivery.checkout.StockDeductor;
import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.AddressBookMapper;
import com.dsc5003.fooddelivery.mapper.CartMapper;
import com.dsc5003.fooddelivery.mapper.DishMapper;
import com.dsc5003.fooddelivery.mapper.OrderDetailMapper;
import com.dsc5003.fooddelivery.mapper.OrderMapper;
import com.dsc5003.fooddelivery.mapper.SetmealMapper;
import com.dsc5003.fooddelivery.mapper.UserMapper;
import com.dsc5003.fooddelivery.model.dto.CheckoutRequest;
import com.dsc5003.fooddelivery.model.entity.AddressBook;
import com.dsc5003.fooddelivery.model.entity.Dish;
import com.dsc5003.fooddelivery.model.entity.OrderDetail;
import com.dsc5003.fooddelivery.model.entity.Orders;
import com.dsc5003.fooddelivery.model.entity.Setmeal;
import com.dsc5003.fooddelivery.model.entity.ShoppingCart;
import com.dsc5003.fooddelivery.model.entity.User;
import com.dsc5003.fooddelivery.model.vo.CheckoutResultVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class CheckoutService {

    /**
     * Packaging is priced by the backend only; clients never submit prices (section 3, principle 2).
     */
    private static final BigDecimal PACK_AMOUNT = new BigDecimal("2.00");

    private final UserMapper userMapper;
    private final CartMapper cartMapper;
    private final AddressBookMapper addressBookMapper;
    private final DishMapper dishMapper;
    private final SetmealMapper setmealMapper;
    private final OrderMapper orderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final StockDeductor stockDeductor;
    private final TransactionTemplate checkoutTx;

    public CheckoutService(UserMapper userMapper, CartMapper cartMapper, AddressBookMapper addressBookMapper,
                           DishMapper dishMapper, SetmealMapper setmealMapper, OrderMapper orderMapper,
                           OrderDetailMapper orderDetailMapper, StockDeductor stockDeductor,
                           PlatformTransactionManager transactionManager,
                           @Value("${app.checkout.isolation:DEFAULT}") String isolation,
                           @Value("${app.checkout.strategy:atomic}") String strategy) {
        this.userMapper = userMapper;
        this.cartMapper = cartMapper;
        this.addressBookMapper = addressBookMapper;
        this.dishMapper = dishMapper;
        this.setmealMapper = setmealMapper;
        this.orderMapper = orderMapper;
        this.orderDetailMapper = orderDetailMapper;
        this.stockDeductor = stockDeductor;
        this.checkoutTx = new TransactionTemplate(transactionManager);
        this.checkoutTx.setIsolationLevel(resolveIsolation(isolation));
        if (!"atomic".equalsIgnoreCase(strategy)) {
            throw new IllegalStateException("M0 supports CHECKOUT_STRATEGY=atomic only; got " + strategy);
        }
    }

    public CheckoutResultVO checkout(Long userId, CheckoutRequest request, String idempotencyKey) {
        String orderNumber = null;
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            try {
                orderNumber = OrderNumbers.fromIdempotencyKey(idempotencyKey);
            } catch (IllegalArgumentException ex) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, ex.getMessage());
            }
        }
        final String number = orderNumber;
        try {
            CheckoutResult result = Objects.requireNonNull(
                    checkoutTx.execute(status -> doCheckout(userId, request, number)));
            return new CheckoutResultVO(result.orderId(), result.orderNumber(), result.amount(), result.status());
        } catch (InsufficientStockException ex) {
            List<Map<String, Object>> details = stockDeductor.inspectShortages(ex.getItems(), ex.getFailedItem());
            throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK,
                    ErrorCode.INSUFFICIENT_STOCK.message(), details);
        }
    }

    /**
     * Transaction body. Lock order: user row -> dishes (id asc) -> setmeals (id asc).
     */
    private CheckoutResult doCheckout(Long userId, CheckoutRequest request, String orderNumber) {
        if (userMapper.lockById(userId) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "User not found");
        }

        // First ordinary SELECT after acquiring the user lock (section 5.8.3).
        if (orderNumber != null) {
            Orders existing = orderMapper.selectByNumber(orderNumber);
            if (existing != null) {
                if (!userId.equals(existing.getUserId())) {
                    throw new BusinessException(ErrorCode.DUPLICATE_KEY,
                            "Idempotency-Key has already been used by another customer");
                }
                return new CheckoutResult(existing.getId(), existing.getNumber(),
                        existing.getAmount(), existing.getStatus());
            }
        }

        User user = userMapper.selectById(userId);
        List<ShoppingCart> lines = cartMapper.selectByUser(userId);
        if (lines.isEmpty()) {
            throw new BusinessException(ErrorCode.CART_EMPTY);
        }

        AddressBook address = request.addressBookId() != null
                ? addressBookMapper.selectByIdAndUser(request.addressBookId(), userId)
                : addressBookMapper.selectDefault(userId);
        if (address == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Please add a delivery address first");
        }

        List<CheckoutItem> items = new ArrayList<>();
        List<Map<String, Object>> offSale = new ArrayList<>();
        for (ShoppingCart line : lines) {
            if (line.getDishId() != null) {
                Dish dish = dishMapper.selectById(line.getDishId());
                if (dish == null) {
                    throw new BusinessException(ErrorCode.NOT_FOUND, "Dish not found: " + line.getName());
                }
                if (!Integer.valueOf(1).equals(dish.getStatus())) {
                    offSale.add(offSalePayload(ItemType.DISH, dish.getId(), dish.getName()));
                    continue;
                }
                items.add(new CheckoutItem(ItemType.DISH, dish.getId(), dish.getName(), dish.getImage(),
                        dish.getPrice(), line.getNumber(), line.getDishFlavor()));
            } else if (line.getSetmealId() != null) {
                Setmeal setmeal = setmealMapper.selectById(line.getSetmealId());
                if (setmeal == null) {
                    throw new BusinessException(ErrorCode.NOT_FOUND, "Setmeal not found: " + line.getName());
                }
                if (!Integer.valueOf(1).equals(setmeal.getStatus())) {
                    offSale.add(offSalePayload(ItemType.SETMEAL, setmeal.getId(), setmeal.getName()));
                    continue;
                }
                items.add(new CheckoutItem(ItemType.SETMEAL, setmeal.getId(), setmeal.getName(),
                        setmeal.getImage(), setmeal.getPrice(), line.getNumber(), null));
            } else {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "Cart line has no item reference");
            }
        }
        if (!offSale.isEmpty()) {
            throw new BusinessException(ErrorCode.ITEM_OFF_SALE, "Item is off sale", offSale);
        }

        items.sort(CheckoutItem.LOCK_ORDER);
        stockDeductor.deductAtomic(items);

        BigDecimal goodsAmount = BigDecimal.ZERO;
        for (CheckoutItem item : items) {
            goodsAmount = goodsAmount.add(item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }
        BigDecimal amount = goodsAmount.add(PACK_AMOUNT).setScale(2, RoundingMode.HALF_UP);

        Orders order = new Orders();
        order.setNumber(orderNumber != null ? orderNumber : OrderNumbers.random());
        order.setStatus(1);
        order.setUserId(userId);
        order.setAddressBookId(address.getId());
        order.setOrderTime(LocalDateTime.now());
        order.setPayMethod(1);
        order.setPayStatus(0);
        order.setAmount(amount);
        order.setRemark(request.remark());
        order.setPhone(address.getPhone());
        order.setAddress(addressSnapshot(address));
        order.setUserName(user == null ? null : user.getName());
        order.setConsignee(address.getConsignee());
        order.setDeliveryStatus(1);
        order.setPackAmount(PACK_AMOUNT);
        order.setTablewareNumber(request.tablewareNumber() == null ? 0 : request.tablewareNumber());
        order.setTablewareStatus(request.tablewareStatus() == null ? 1 : request.tablewareStatus());
        orderMapper.insert(order);

        List<OrderDetail> details = new ArrayList<>();
        for (CheckoutItem item : items) {
            OrderDetail detail = new OrderDetail();
            detail.setName(item.name());
            detail.setImage(item.image() == null ? "" : item.image());
            detail.setOrderId(order.getId());
            detail.setDishId(item.type() == ItemType.DISH ? item.id() : null);
            detail.setSetmealId(item.type() == ItemType.SETMEAL ? item.id() : null);
            detail.setDishFlavor(item.dishFlavor());
            detail.setNumber(item.quantity());
            detail.setAmount(item.unitPrice());
            details.add(detail);
        }
        orderDetailMapper.batchInsert(details);
        cartMapper.deleteByUser(userId);

        return new CheckoutResult(order.getId(), order.getNumber(), order.getAmount(), 1);
    }

    private Map<String, Object> offSalePayload(ItemType type, Long id, String name) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", type.key());
        item.put("id", id);
        item.put("name", name);
        return item;
    }

    private String addressSnapshot(AddressBook address) {
        List<String> parts = new ArrayList<>();
        addPart(parts, address.getProvinceName());
        addPart(parts, address.getCityName());
        addPart(parts, address.getDistrictName());
        addPart(parts, address.getDetail());
        return String.join(" ", parts);
    }

    private void addPart(List<String> parts, String value) {
        if (value != null && !value.isBlank()) {
            parts.add(value.trim());
        }
    }

    private int resolveIsolation(String isolation) {
        if (isolation == null || isolation.isBlank() || "DEFAULT".equalsIgnoreCase(isolation)) {
            return TransactionDefinition.ISOLATION_DEFAULT;
        }
        return switch (isolation.toUpperCase()) {
            case "READ_COMMITTED" -> TransactionDefinition.ISOLATION_READ_COMMITTED;
            case "REPEATABLE_READ" -> TransactionDefinition.ISOLATION_REPEATABLE_READ;
            default -> throw new IllegalStateException("Unsupported CHECKOUT_ISOLATION: " + isolation);
        };
    }

    private record CheckoutResult(Long orderId, String orderNumber, BigDecimal amount, Integer status) {
    }
}
