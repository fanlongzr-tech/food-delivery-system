package com.dsc5003.fooddelivery.checkout;

public enum ItemType {

    DISH("dish"),
    SETMEAL("setmeal");

    private final String key;

    ItemType(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
