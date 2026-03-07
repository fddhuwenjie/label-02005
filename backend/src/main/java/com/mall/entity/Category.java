package com.mall.entity;

import lombok.Data;

/**
 * 商品分类实体类
 */
@Data
public class Category {
    private Long id;
    /** 分类名称 */
    private String name;
    /** 分类图标 */
    private String icon;
    /** 排序值 */
    private Integer sortOrder;
}
