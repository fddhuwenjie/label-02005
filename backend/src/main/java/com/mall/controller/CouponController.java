package com.mall.controller;

import com.mall.common.Result;
import com.mall.entity.Coupon;
import com.mall.entity.User;
import com.mall.entity.UserCoupon;
import com.mall.mapper.CouponMapper;
import com.mall.mapper.UserCouponMapper;
import com.mall.service.CouponService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;
    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;

    // ==================== 管理端接口 ====================

    @GetMapping("/api/admin/coupon/list")
    public Result<?> adminList() {
        return Result.ok(couponMapper.findAll());
    }

    @PostMapping("/api/admin/coupon/create")
    public Result<?> adminCreate(@RequestBody Coupon coupon) {
        if (coupon.getType() == 1 && (coupon.getAmount() == null || coupon.getAmount().compareTo(BigDecimal.ZERO) <= 0)) {
            return Result.error("满减券面额必须大于0");
        }
        if (coupon.getType() == 2 && (coupon.getDiscount() == null || coupon.getDiscount().compareTo(BigDecimal.ZERO) <= 0 || coupon.getDiscount().compareTo(BigDecimal.ONE) >= 0)) {
            return Result.error("折扣率必须在0-1之间（如0.8表示8折）");
        }
        if (coupon.getMinAmount() == null) coupon.setMinAmount(BigDecimal.ZERO);
        if (coupon.getTotalCount() == null || coupon.getTotalCount() <= 0) {
            return Result.error("发放总量必须大于0");
        }
        couponService.createCoupon(coupon);
        return Result.ok(coupon);
    }

    @PutMapping("/api/admin/coupon/update")
    public Result<?> adminUpdate(@RequestBody Coupon coupon) {
        couponService.updateCoupon(coupon);
        return Result.ok();
    }

    @DeleteMapping("/api/admin/coupon/delete/{id}")
    public Result<?> adminDelete(@PathVariable Long id) {
        couponMapper.deleteById(id);
        return Result.ok();
    }

    @PostMapping("/api/admin/coupon/grant")
    public Result<?> adminGrant(@RequestBody Map<String, Object> params) {
        Long userId = Long.valueOf(params.get("userId").toString());
        Long couponId = Long.valueOf(params.get("couponId").toString());
        try {
            couponService.grantToUser(userId, couponId);
            return Result.ok();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    // ==================== 用户端接口 ====================

    @GetMapping("/api/coupon/available")
    public Result<?> availableList() {
        return Result.ok(couponMapper.findAvailable());
    }

    @PostMapping("/api/coupon/receive/{id}")
    public Result<?> receive(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) return Result.error("请先登录");
        try {
            UserCoupon uc = couponService.receiveCoupon(user.getId(), id);
            return Result.ok(uc);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/api/user/coupon/list")
    public Result<?> myCoupons(@RequestParam(required = false) Integer status, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) return Result.error("请先登录");
        userCouponMapper.expireCoupons();
        List<UserCoupon> list;
        if (status == null || status == -1) {
            list = userCouponMapper.findByUserId(user.getId(), null);
        } else {
            list = userCouponMapper.findByUserId(user.getId(), status);
        }
        return Result.ok(list);
    }

    @PostMapping("/api/user/coupon/availableForOrder")
    public Result<?> availableForOrder(@RequestBody Map<String, Object> params, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) return Result.error("请先登录");
        BigDecimal amount = new BigDecimal(params.get("amount").toString());
        Long userCouponId = params.get("userCouponId") != null ? Long.valueOf(params.get("userCouponId").toString()) : null;

        List<UserCoupon> list = couponService.getAvailableCoupons(user.getId(), amount);

        BigDecimal discount = BigDecimal.ZERO;
        UserCoupon selected = null;
        if (userCouponId != null) {
            for (UserCoupon uc : list) {
                if (uc.getId().equals(userCouponId)) {
                    selected = uc;
                    discount = couponService.calculateDiscount(uc.getCoupon(), amount);
                    break;
                }
            }
        }

        Map<String, Object> result = Map.of(
            "coupons", list,
            "selectedCoupon", selected != null ? selected : null,
            "discount", discount,
            "payAmount", amount.subtract(discount).max(BigDecimal.ZERO)
        );
        return Result.ok(result);
    }
}
