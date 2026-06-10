package com.mall.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户优惠券领取记录
 */
@Data
public class UserCoupon {
    private Long id;
    /** 用户ID */
    private Long userId;
    /** 优惠券模板ID */
    private Long couponId;
    /** 状态：0-未使用 1-已锁定（下单中） 2-已使用 3-已过期 */
    private Integer status;
    /** 关联订单ID（已锁定/已使用时填充） */
    private Long orderId;
    /** 领取时间 */
    private LocalDateTime receivedAt;
    /** 使用时间 */
    private LocalDateTime usedAt;

    /** 关联的优惠券模板（查询时填充） */
    private Coupon coupon;
    /** 本次订单实际优惠金额（计算时填充，不入库） */
    private BigDecimal discountAmount;
}
