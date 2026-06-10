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
    /** 商品总金额 */
    private BigDecimal totalAmount;
    /** 优惠金额 */
    private BigDecimal discountAmount;
    /** 实付金额 */
    private BigDecimal payAmount;
    /** 使用的用户优惠券ID */
    private Long userCouponId;
    /** 订单状态：0-待付款 1-已付款 2-已发货 3-已完成 4-已取消 */
    private Integer status;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 订单明细（查询时填充） */
    private List<OrderItem> items;
}
