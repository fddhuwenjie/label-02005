package com.mall.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 优惠券创建/更新参数
 */
@Data
public class CouponDTO {
    private Long id;
    private String name;
    private Integer type;
    private BigDecimal value;
    private BigDecimal minAmount;
    private Integer totalCount;
    private Integer receiveLimit;
    private Integer distributeType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 手动发放时的目标用户列表 */
    private List<Long> userIds;
    /** 关联的优惠券ID（发放时） */
    private Long couponId;
}
