package com.mall.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Coupon {
    private Long id;
    private String name;
    private Integer type;
    private BigDecimal amount;
    private BigDecimal discount;
    private BigDecimal minAmount;
    private Integer totalCount;
    private Integer takeCount;
    private Integer usedCount;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer autoReceive;
    private Integer status;
    private LocalDateTime createdAt;
}
