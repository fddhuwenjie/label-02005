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

    @Transactional(rollbackFor = Exception.class)
    public UserCoupon receiveCoupon(Long userId, Long couponId) {
        Coupon coupon = couponMapper.findById(couponId);
        if (coupon == null) {
            throw new RuntimeException("优惠券不存在");
        }
        if (coupon.getStatus() != 1) {
            throw new RuntimeException("优惠券已下架");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(coupon.getStartTime())) {
            throw new RuntimeException("优惠券活动尚未开始");
        }
        if (now.isAfter(coupon.getEndTime())) {
            throw new RuntimeException("优惠券已过期");
        }

        UserCoupon existing = userCouponMapper.findByUserAndCoupon(userId, couponId);
        if (existing != null) {
            throw new RuntimeException("您已领取过该优惠券");
        }

        int affected = couponMapper.incrementTakeCount(couponId);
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

    @Transactional(rollbackFor = Exception.class)
    public void autoReceiveForUser(Long userId) {
        List<Coupon> autoCoupons = couponMapper.findAutoReceive();
        for (Coupon coupon : autoCoupons) {
            UserCoupon existing = userCouponMapper.findByUserAndCoupon(userId, coupon.getId());
            if (existing == null) {
                try {
                    int affected = couponMapper.incrementTakeCount(coupon.getId());
                    if (affected > 0) {
                        UserCoupon userCoupon = new UserCoupon();
                        userCoupon.setUserId(userId);
                        userCoupon.setCouponId(coupon.getId());
                        userCoupon.setStatus(0);
                        userCouponMapper.insert(userCoupon);
                        log.info("自动发放优惠券: userId={}, couponId={}", userId, coupon.getId());
                    }
                } catch (Exception e) {
                    log.warn("自动发放优惠券失败: userId={}, couponId={}", userId, coupon.getId(), e);
                }
            }
        }
    }

    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal orderAmount) {
        if (coupon.getType() == 1) {
            return coupon.getAmount();
        } else {
            BigDecimal discount = orderAmount.multiply(BigDecimal.ONE.subtract(coupon.getDiscount()))
                    .setScale(2, RoundingMode.HALF_UP);
            return discount;
        }
    }

    public List<UserCoupon> getAvailableCoupons(Long userId, BigDecimal orderAmount) {
        userCouponMapper.expireCoupons();
        return userCouponMapper.findAvailableByUserId(userId, orderAmount);
    }

    @Transactional(rollbackFor = Exception.class)
    public void useCoupon(Long userCouponId, Long orderId) {
        UserCoupon userCoupon = userCouponMapper.findById(userCouponId);
        if (userCoupon == null) {
            throw new RuntimeException("优惠券不存在");
        }
        if (userCoupon.getStatus() != 0) {
            throw new RuntimeException("优惠券不可用");
        }
        userCouponMapper.useCoupon(userCouponId, orderId);
        couponMapper.incrementUsedCount(userCoupon.getCouponId());
        log.info("优惠券核销成功: userCouponId={}, orderId={}", userCouponId, orderId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void returnCoupon(Long userCouponId) {
        UserCoupon userCoupon = userCouponMapper.findById(userCouponId);
        if (userCoupon == null || userCoupon.getStatus() != 1) {
            return;
        }
        userCouponMapper.returnCoupon(userCouponId);
        couponMapper.decrementUsedCount(userCoupon.getCouponId());
        log.info("优惠券退回成功: userCouponId={}", userCouponId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void grantToUser(Long userId, Long couponId) {
        UserCoupon existing = userCouponMapper.findByUserAndCoupon(userId, couponId);
        if (existing != null) {
            throw new RuntimeException("该用户已拥有此优惠券");
        }
        Coupon coupon = couponMapper.findById(couponId);
        if (coupon == null) {
            throw new RuntimeException("优惠券不存在");
        }
        if (coupon.getTakeCount() >= coupon.getTotalCount()) {
            throw new RuntimeException("优惠券已领完");
        }
        couponMapper.incrementTakeCount(couponId);
        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(couponId);
        userCoupon.setStatus(0);
        userCouponMapper.insert(userCoupon);
        log.info("手动发放优惠券: userId={}, couponId={}", userId, couponId);
    }

    public Coupon createCoupon(Coupon coupon) {
        if (coupon.getType() == 1) {
            coupon.setDiscount(null);
        } else {
            coupon.setAmount(null);
        }
        if (coupon.getTakeCount() == null) coupon.setTakeCount(0);
        if (coupon.getUsedCount() == null) coupon.setUsedCount(0);
        if (coupon.getStatus() == null) coupon.setStatus(1);
        if (coupon.getAutoReceive() == null) coupon.setAutoReceive(0);
        couponMapper.insert(coupon);
        return coupon;
    }

    public void updateCoupon(Coupon coupon) {
        if (coupon.getType() == 1) {
            coupon.setDiscount(null);
        } else {
            coupon.setAmount(null);
        }
        couponMapper.update(coupon);
    }
}
