package com.dsc5003.fooddelivery.common;

public record KeysetPage<T>(java.util.List<T> records, String nextCursor, boolean hasMore) {
}
