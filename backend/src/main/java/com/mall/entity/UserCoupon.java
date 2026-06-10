package com.mall.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserCoupon {
    private Long id;
    private Long userId;
    private Long couponId;
    private Integer status;
    private Long orderId;
    private LocalDateTime usedAt;
    private LocalDateTime createdAt;
    private String couponName;
    private Integer couponType;
    private java.math.BigDecimal couponValue;
    private java.math.BigDecimal couponMinAmount;
    private LocalDateTime couponStartTime;
    private LocalDateTime couponEndTime;
}
