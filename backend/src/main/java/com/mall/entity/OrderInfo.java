package com.mall.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单实体类
 */
@Data
public class OrderInfo {
    private Long id;
    /** 订单编号 */
    private String orderNo;
    /** 用户ID */
    private Long userId;
    /** 订单原始金额（未优惠前） */
    private BigDecimal originalAmount;
    /** 本单优惠金额 */
    private BigDecimal discountAmount;
    /** 订单实付/应付金额（已扣除优惠） */
    private BigDecimal totalAmount;
    /** 使用的用户优惠券ID（user_coupon.id） */
    private Long userCouponId;
    /** 订单状态：0-待付款 1-已付款 2-已发货 3-已完成 4-已取消 */
    private Integer status;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 订单明细（查询时填充） */
    private List<OrderItem> items;
}
