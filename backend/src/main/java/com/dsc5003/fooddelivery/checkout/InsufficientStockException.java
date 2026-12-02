package com.dsc5003.fooddelivery.checkout;

import java.util.List;

/**
 * Internal signal that an atomic stock update affected zero rows.
 * The checkout transaction rolls back; the caller then inspects fresh stock for the 42201 details.
 */
public class InsufficientStockException extends RuntimeException {

    private final transient List<CheckoutItem> items;
    private final transient CheckoutItem failedItem;

    public InsufficientStockException(List<CheckoutItem> items, CheckoutItem failedItem) {
        super("Insufficient stock: " + failedItem.name());
        this.items = items;
        this.failedItem = failedItem;
    }

    public List<CheckoutItem> getItems() {
        return items;
    }

    public CheckoutItem getFailedItem() {
        return failedItem;
    }
}
