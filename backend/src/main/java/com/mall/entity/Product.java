package com.mall.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品实体类
 */
@Data
public class Product {
    private Long id;
    /** 商品名称 */
    private String name;
    /** 商品描述 */
    private String description;
    /** 售价 */
    private BigDecimal price;
    /** 原价（划线价） */
    private BigDecimal originalPrice;
    /** 主图地址 */
    private String image;
    /** 多图地址（逗号分隔） */
    private String images;
    /** 分类ID */
    private Long categoryId;
    /** 库存 */
    private Integer stock;
    /** 销量 */
    private Integer sales;
    /** 创建时间 */
    private LocalDateTime createdAt;
}
