package com.dsc5003.fooddelivery.common;

import java.util.List;

/**
 * OFFSET pagination envelope (section 5.3).
 */
public record PageResult<T>(List<T> records, long total, int page, int size) {
}
