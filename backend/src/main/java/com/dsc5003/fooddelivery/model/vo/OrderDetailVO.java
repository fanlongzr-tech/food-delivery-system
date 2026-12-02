package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailVO(Long id, String number, Integer status, Integer payStatus, BigDecimal amount,
                            BigDecimal packAmount, String remark, LocalDateTime orderTime,
                            LocalDateTime checkoutTime, LocalDateTime cancelTime, String cancelReason,
                            String rejectionReason, String consignee, String phone, String address,
                            String userName, String customerNickname, Integer tablewareNumber,
                            Integer tablewareStatus, List<OrderItemVO> items) {
}
