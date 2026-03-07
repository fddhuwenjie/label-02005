package com.mall.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 购物车实体类
 */
@Data
public class Cart {
    private Long id;
    /** 用户ID */
    private Long userId;
    /** 商品ID */
    private Long productId;
    /** 数量 */
    private Integer quantity;
    /** 是否选中（1选中 0未选中） */
    private Integer checked;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 关联的商品信息（查询时填充） */
    private Product product;
}
