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
    private LocalDateTime usedTime;
    private LocalDateTime createdAt;
    private Coupon coupon;
}
