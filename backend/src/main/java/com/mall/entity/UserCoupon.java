package com.mall.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserCoupon {
    private Long id;
    private Long userId;
    private Long couponId;
    private String couponName;
    private Integer type;
    private BigDecimal value;
    private BigDecimal minAmount;
    private Integer status;
    private Long orderId;
    private LocalDateTime receiveTime;
    private LocalDateTime useTime;
    private LocalDateTime expireTime;
    private LocalDateTime createdAt;
}
