package com.dsc5003.fooddelivery.checkout;

import com.dsc5003.fooddelivery.mapper.DishMapper;
import com.dsc5003.fooddelivery.mapper.SetmealMapper;
import com.dsc5003.fooddelivery.model.entity.Dish;
import com.dsc5003.fooddelivery.model.entity.Setmeal;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class StockDeductor {

    private final DishMapper dishMapper;
    private final SetmealMapper setmealMapper;

    public StockDeductor(DishMapper dishMapper, SetmealMapper setmealMapper) {
        this.dishMapper = dishMapper;
        this.setmealMapper = setmealMapper;
    }

    /**
     * Deducts every line in deterministic lock order using the selected strategy.
     * naive is the intentional lost-update demo; atomic is the production default;
     * pessimistic holds an explicit row lock until commit.
     */
    public void deduct(List<CheckoutItem> items, StockStrategy strategy) {
        List<CheckoutItem> ordered = items.stream().sorted(CheckoutItem.LOCK_ORDER).toList();
        for (CheckoutItem item : ordered) {
            boolean ok = switch (strategy) {
                case NAIVE -> deductNaive(item);
                case ATOMIC -> deductAtomicOne(item);
                case PESSIMISTIC -> deductPessimistic(item);
            };
            if (!ok) {
                throw new InsufficientStockException(items, item);
            }
        }
    }

    private boolean deductNaive(CheckoutItem item) {
        Integer stock = item.type() == ItemType.DISH
                ? dishMapper.selectStock(item.id())
                : setmealMapper.selectStock(item.id());
        if (stock == null || stock < item.quantity()) {
            return false;
        }
        int updated = item.type() == ItemType.DISH
                ? dishMapper.updateStockAbsolute(item.id(), stock - item.quantity())
                : setmealMapper.updateStockAbsolute(item.id(), stock - item.quantity());
        return updated == 1;
    }

    private boolean deductAtomicOne(CheckoutItem item) {
        int updated = item.type() == ItemType.DISH
                ? dishMapper.deductAtomic(item.id(), item.quantity())
                : setmealMapper.deductAtomic(item.id(), item.quantity());
        return updated == 1;
    }

    private boolean deductPessimistic(CheckoutItem item) {
        Integer stock;
        if (item.type() == ItemType.DISH) {
            Dish dish = dishMapper.selectForUpdate(item.id());
            stock = dish == null ? null : dish.getStock();
        } else {
            Setmeal setmeal = setmealMapper.selectForUpdate(item.id());
            stock = setmeal == null ? null : setmeal.getStock();
        }
        if (stock == null || stock < item.quantity()) {
            return false;
        }
        int updated = item.type() == ItemType.DISH
                ? dishMapper.deductLocked(item.id(), item.quantity())
                : setmealMapper.deductLocked(item.id(), item.quantity());
        return updated == 1;
    }

    /**
     * Called after the checkout transaction has rolled back. FOR UPDATE is a current read, so the
     * details report committed stock rather than a stale REPEATABLE READ snapshot (section 5.3).
     */
    public List<Map<String, Object>> inspectShortages(List<CheckoutItem> items, CheckoutItem failedItem) {
        List<Map<String, Object>> details = new ArrayList<>();
        items.stream().sorted(CheckoutItem.LOCK_ORDER).forEach(item -> {
            Integer stock = null;
            if (item.type() == ItemType.DISH) {
                Dish dish = dishMapper.selectForUpdate(item.id());
                if (dish != null) {
                    stock = dish.getStock();
                }
            } else {
                Setmeal setmeal = setmealMapper.selectForUpdate(item.id());
                if (setmeal != null) {
                    stock = setmeal.getStock();
                }
            }
            if (stock != null && stock < item.quantity()) {
                details.add(shortage(item.type(), item.id(), item.name(), item.quantity(), stock));
            }
        });
        if (details.isEmpty() && failedItem != null) {
            Integer stock = failedItem.type() == ItemType.DISH
                    ? stockOfDish(failedItem.id())
                    : stockOfSetmeal(failedItem.id());
            details.add(shortage(failedItem.type(), failedItem.id(), failedItem.name(),
                    failedItem.quantity(), stock));
        }
        return details;
    }

    public static Map<String, Object> shortage(ItemType type, Long id, String name, int requested, Integer stock) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", type.key());
        item.put("id", id);
        item.put("name", name);
        item.put("requested", requested);
        item.put("stock", stock == null ? 0 : stock);
        return item;
    }

    private Integer stockOfDish(Long id) {
        Dish dish = dishMapper.selectForUpdate(id);
        return dish == null ? 0 : dish.getStock();
    }

    private Integer stockOfSetmeal(Long id) {
        Setmeal setmeal = setmealMapper.selectForUpdate(id);
        return setmeal == null ? 0 : setmeal.getStock();
    }
}
