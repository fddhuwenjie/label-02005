package com.mall.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponCreateDTO {
    @NotBlank(message = "优惠券名称不能为空")
    private String name;
    @NotNull(message = "优惠券类型不能为空")
    @Min(value = 1, message = "类型：1-满减券 2-折扣券")
    @Max(value = 2, message = "类型：1-满减券 2-折扣券")
    private Integer type;
    @NotNull(message = "面额/折扣率不能为空")
    @DecimalMin(value = "0.01", message = "面额/折扣率必须大于0")
    private BigDecimal value;
    @NotNull(message = "使用门槛不能为空")
    @DecimalMin(value = "0", message = "使用门槛不能为负数")
    private BigDecimal minAmount;
    @NotNull(message = "发放总量不能为空")
    @Min(value = 1, message = "发放总量至少为1")
    private Integer totalCount;
    @Min(value = 1, message = "每人限领至少为1")
    private Integer receiveLimit = 1;
    @NotNull(message = "发放方式不能为空")
    @Min(value = 1, message = "发放方式：1-手动发放 2-全站自动领取")
    @Max(value = 2, message = "发放方式：1-手动发放 2-全站自动领取")
    private Integer distributeType;
    @NotNull(message = "有效期开始时间不能为空")
    private LocalDateTime startTime;
    @NotNull(message = "有效期结束时间不能为空")
    private LocalDateTime endTime;
}
