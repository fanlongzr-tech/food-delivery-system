package com.dsc5003.fooddelivery.checkout;

import java.math.BigDecimal;
import java.util.Comparator;

/**
 * One priced cart line. The catalog price is authoritative; the cart amount is display-only.
 */
public record CheckoutItem(ItemType type, Long id, String name, String image,
                           BigDecimal unitPrice, int quantity, String dishFlavor) {

    /**
     * Deterministic lock order: dish by id, then setmeal by id (section 5.8.5).
     */
    public static final Comparator<CheckoutItem> LOCK_ORDER =
            Comparator.comparingInt((CheckoutItem item) -> item.type() == ItemType.DISH ? 0 : 1)
                    .thenComparing(CheckoutItem::id);
}
