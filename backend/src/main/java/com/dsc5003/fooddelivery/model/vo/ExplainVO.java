package com.dsc5003.fooddelivery.model.vo;

import java.util.List;
import java.util.Map;

public record ExplainVO(String query, List<Map<String, Object>> plan) {
}
