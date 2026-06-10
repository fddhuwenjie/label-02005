package com.mall.dto;

import lombok.Data;
import java.util.List;

@Data
public class CouponGrantDTO {
    private Long couponId;
    private List<Long> userIds;
}
