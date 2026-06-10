package com.mall.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券模板实体
 */
@Data
public class Coupon {
    private Long id;
    /** 优惠券名称 */
    private String name;
    /** 类型：1-满减券 2-折扣券 */
    private Integer type;
    /** 面额（满减为金额，折扣为折扣值，如 9 表示9折） */
    private BigDecimal value;
    /** 使用门槛（订单满该金额可用，0表示无门槛） */
    private BigDecimal minAmount;
    /** 发放总量 */
    private Integer totalCount;
    /** 已发放数量 */
    private Integer issuedCount;
    /** 每人限领次数 */
    private Integer receiveLimit;
    /** 发放方式：1-手动发放 2-全站自动领取 */
    private Integer distributeType;
    /** 生效时间 */
    private LocalDateTime startTime;
    /** 失效时间 */
    private LocalDateTime endTime;
    /** 状态：0-禁用 1-启用 */
    private Integer status;
    /** 乐观锁版本号 */
    private Integer version;
    /** 创建时间 */
    private LocalDateTime createdAt;
}
