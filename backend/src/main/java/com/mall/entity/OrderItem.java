package com.mall.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单明细实体类
 */
@Data
public class OrderItem {
    private Long id;
    /** 订单ID */
    private Long orderId;
    /** 商品ID */
    private Long productId;
    /** 商品名称（下单时快照） */
    private String productName;
    /** 商品图片（下单时快照） */
    private String productImage;
    /** 商品单价（下单时快照） */
    private BigDecimal price;
    /** 购买数量 */
    private Integer quantity;
    /** 创建时间 */
    private LocalDateTime createdAt;
}
