package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.CouponCreateDTO;
import com.mall.dto.CouponGrantDTO;
import com.mall.entity.Coupon;
import com.mall.service.CouponService;
import com.mall.service.UserCouponService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/admin/coupon")
@RequiredArgsConstructor
public class AdminCouponController {

    private final CouponService couponService;
    private final UserCouponService userCouponService;

    @GetMapping("/list")
    public Result<?> list() {
        List<Coupon> list = couponService.findAll();
        return Result.ok(list);
    }

    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        Coupon coupon = couponService.findById(id);
        if (coupon == null) {
            return Result.error("优惠券不存在");
        }
        return Result.ok(coupon);
    }

    @PostMapping("/create")
    public Result<?> create(@RequestBody CouponCreateDTO dto) {
        log.info("创建优惠券: {}", dto);
        if (dto.getName() == null || dto.getName().isEmpty()) {
            return Result.error("优惠券名称不能为空");
        }
        if (dto.getType() == null || (dto.getType() != 1 && dto.getType() != 2)) {
            return Result.error("优惠券类型错误");
        }
        if (dto.getValue() == null || dto.getValue().signum() <= 0) {
            return Result.error("面额/折扣率不能为空且必须大于0");
        }
        if (dto.getType() == 2 && dto.getValue().compareTo(new java.math.BigDecimal("1")) >= 0) {
            return Result.error("折扣券折扣率必须小于1");
        }
        if (dto.getMinAmount() == null || dto.getMinAmount().signum() < 0) {
            return Result.error("使用门槛不能为负");
        }
        if (dto.getTotalCount() == null || dto.getTotalCount() <= 0) {
            return Result.error("发放总量必须大于0");
        }
        if (dto.getStartTime() == null || dto.getEndTime() == null) {
            return Result.error("有效期不能为空");
        }
        if (dto.getEndTime().isBefore(dto.getStartTime())) {
            return Result.error("结束时间不能早于开始时间");
        }
        if (dto.getReceiveType() == null || (dto.getReceiveType() != 1 && dto.getReceiveType() != 2)) {
            return Result.error("领取方式错误");
        }
        try {
            Coupon coupon = couponService.createCoupon(dto);
            return Result.ok(coupon);
        } catch (Exception e) {
            log.error("创建优惠券失败", e);
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    @PutMapping("/status/{id}")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        log.info("更新优惠券状态: id={}, status={}", id, status);
        try {
            couponService.updateStatus(id, status);
            return Result.ok(null);
        } catch (Exception e) {
            log.error("更新优惠券状态失败", e);
            return Result.error("更新失败");
        }
    }

    @PostMapping("/grant")
    public Result<?> grant(@RequestBody CouponGrantDTO dto) {
        log.info("发放优惠券: couponId={}, userIds={}", dto.getCouponId(), dto.getUserIds());
        if (dto.getCouponId() == null) {
            return Result.error("优惠券ID不能为空");
        }
        if (dto.getUserIds() == null || dto.getUserIds().isEmpty()) {
            return Result.error("用户ID列表不能为空");
        }
        try {
            int successCount = 0;
            int failCount = 0;
            for (Long userId : dto.getUserIds()) {
                try {
                    userCouponService.grantCoupon(userId, dto.getCouponId());
                    successCount++;
                } catch (Exception e) {
                    failCount++;
                    log.warn("发放优惠券失败: userId={}, reason={}", userId, e.getMessage());
                }
            }
            return Result.ok("发放完成，成功" + successCount + "张，失败" + failCount + "张");
        } catch (Exception e) {
            log.error("发放优惠券异常", e);
            return Result.error("发放失败: " + e.getMessage());
        }
    }
}
