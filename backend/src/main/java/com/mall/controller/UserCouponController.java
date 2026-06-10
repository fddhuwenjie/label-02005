package com.mall.controller;

import com.mall.common.Result;
import com.mall.entity.UserCoupon;
import com.mall.mapper.UserCouponMapper;
import com.mall.service.CouponService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/user-coupon")
@RequiredArgsConstructor
public class UserCouponController {

    private final UserCouponMapper userCouponMapper;
    private final CouponService couponService;

    @GetMapping("/list")
    public Result<?> list(HttpSession session) {
        com.mall.entity.User user = (com.mall.entity.User) session.getAttribute("user");
        userCouponMapper.expireCoupons();
        List<UserCoupon> coupons = userCouponMapper.findByUserId(user.getId());
        return Result.ok(coupons);
    }

    @GetMapping("/available")
    public Result<?> available(@RequestParam BigDecimal totalAmount, HttpSession session) {
        com.mall.entity.User user = (com.mall.entity.User) session.getAttribute("user");
        List<UserCoupon> coupons = couponService.getAvailableCoupons(user.getId(), totalAmount);
        return Result.ok(coupons);
    }

    @PostMapping("/claim/{couponId}")
    public Result<?> claim(@PathVariable Long couponId, HttpSession session) {
        com.mall.entity.User user = (com.mall.entity.User) session.getAttribute("user");
        try {
            UserCoupon userCoupon = couponService.claimCoupon(user.getId(), couponId);
            return Result.ok(userCoupon);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
