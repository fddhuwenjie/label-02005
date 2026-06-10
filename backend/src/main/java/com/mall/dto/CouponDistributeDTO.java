package com.mall.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class CouponDistributeDTO {
    @NotNull(message = "优惠券ID不能为空")
    private Long couponId;
    @NotEmpty(message = "用户ID列表不能为空")
    private List<Long> userIds;
}
