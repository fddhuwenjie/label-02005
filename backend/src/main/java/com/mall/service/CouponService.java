package com.mall.service;

import com.mall.entity.Coupon;
import com.mall.entity.UserCoupon;
import com.mall.mapper.CouponMapper;
import com.mall.mapper.UserCouponMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;

    @Transactional
    public UserCoupon claimCoupon(Long userId, Long couponId) {
        Coupon coupon = couponMapper.findById(couponId);
        if (coupon == null) {
            throw new RuntimeException("优惠券不存在");
        }
        if (coupon.getStatus() != 1) {
            throw new RuntimeException("优惠券已禁用");
        }
        if (coupon.getDistributeType() != 2) {
            throw new RuntimeException("该优惠券不支持自动领取");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
            throw new RuntimeException("优惠券不在有效期内");
        }

        int userCouponCount = couponMapper.countByUserAndCoupon(userId, couponId);
        if (userCouponCount >= coupon.getReceiveLimit()) {
            throw new RuntimeException("已达到领取上限");
        }

        int affected = couponMapper.increaseIssuedCount(couponId);
        if (affected == 0) {
            throw new RuntimeException("优惠券已被领完");
        }

        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(couponId);
        userCoupon.setStatus(0);
        userCouponMapper.insert(userCoupon);

        log.info("用户领取优惠券成功: userId={}, couponId={}, userCouponId={}", userId, couponId, userCoupon.getId());
        return userCoupon;
    }

    @Transactional
    public void distributeCoupon(Long couponId, List<Long> userIds) {
        Coupon coupon = couponMapper.findById(couponId);
        if (coupon == null) {
            throw new RuntimeException("优惠券不存在");
        }

        for (Long userId : userIds) {
            int userCouponCount = couponMapper.countByUserAndCoupon(userId, couponId);
            if (userCouponCount >= coupon.getReceiveLimit()) {
                log.warn("用户已达到领取上限，跳过: userId={}, couponId={}", userId, couponId);
                continue;
            }

            int affected = couponMapper.increaseIssuedCount(couponId);
            if (affected == 0) {
                log.warn("优惠券已发完，停止发放: couponId={}", couponId);
                break;
            }

            UserCoupon userCoupon = new UserCoupon();
            userCoupon.setUserId(userId);
            userCoupon.setCouponId(couponId);
            userCoupon.setStatus(0);
            userCouponMapper.insert(userCoupon);
            log.info("手动发放优惠券: userId={}, couponId={}", userId, couponId);
        }
    }

    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal totalAmount) {
        if (coupon.getType() == 1) {
            return coupon.getValue();
        } else if (coupon.getType() == 2) {
            BigDecimal payRate = coupon.getValue().divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP);
            BigDecimal payAmount = totalAmount.multiply(payRate).setScale(2, RoundingMode.HALF_UP);
            return totalAmount.subtract(payAmount);
        }
        return BigDecimal.ZERO;
    }

    public List<UserCoupon> getAvailableCoupons(Long userId, BigDecimal totalAmount) {
        userCouponMapper.expireCoupons();
        return userCouponMapper.findAvailableByUserId(userId, totalAmount);
    }
}
