package com.mall.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponCreateDTO {
    private String name;
    private Integer type;
    private BigDecimal value;
    private BigDecimal minAmount;
    private Integer totalCount;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer receiveType;
}
