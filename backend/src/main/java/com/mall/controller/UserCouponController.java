package com.mall.controller;

import com.mall.common.Result;
import com.mall.entity.Coupon;
import com.mall.entity.User;
import com.mall.entity.UserCoupon;
import com.mall.service.CouponService;
import com.mall.service.UserCouponService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/coupon")
@RequiredArgsConstructor
public class UserCouponController {

    private final CouponService couponService;
    private final UserCouponService userCouponService;

    @GetMapping("/available")
    public Result<?> availableCoupons() {
        List<Coupon> list = couponService.findAvailable();
        return Result.ok(list);
    }

    @GetMapping("/my")
    public Result<?> myCoupons(HttpSession session,
                               @RequestParam(required = false) Integer status) {
        User user = (User) session.getAttribute("user");
        log.debug("查询我的优惠券: userId={}, status={}", user.getId(), status);
        List<UserCoupon> list;
        if (status != null) {
            list = userCouponService.findByUserIdAndStatus(user.getId(), status);
        } else {
            list = userCouponService.findByUserId(user.getId());
        }
        return Result.ok(list);
    }

    @GetMapping("/usable")
    public Result<?> usableCoupons(HttpSession session,
                                   @RequestParam BigDecimal amount) {
        User user = (User) session.getAttribute("user");
        log.debug("查询可用优惠券: userId={}, amount={}", user.getId(), amount);
        List<UserCoupon> list = userCouponService.findAvailableByUserId(user.getId(), amount);
        return Result.ok(list);
    }

    @PostMapping("/receive/{id}")
    public Result<?> receive(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("用户领取优惠券: userId={}, couponId={}", user.getId(), id);
        try {
            UserCoupon userCoupon = userCouponService.receiveCoupon(user.getId(), id);
            return Result.ok(userCoupon);
        } catch (Exception e) {
            log.warn("领取优惠券失败: userId={}, couponId={}, reason={}",
                    user.getId(), id, e.getMessage());
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/received/{couponId}")
    public Result<?> hasReceived(@PathVariable Long couponId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        boolean received = userCouponService.hasReceived(user.getId(), couponId);
        return Result.ok(received);
    }

    @PostMapping("/calculate")
    public Result<?> calculateDiscount(@RequestParam Long userCouponId,
                                       @RequestParam BigDecimal amount) {
        BigDecimal discount = userCouponService.calculateDiscount(userCouponId, amount);
        return Result.ok(discount);
    }
}
