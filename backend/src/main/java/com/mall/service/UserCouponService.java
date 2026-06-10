package com.mall.service;

import com.mall.entity.Coupon;
import com.mall.entity.UserCoupon;
import com.mall.mapper.UserCouponMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserCouponService {

    private final UserCouponMapper userCouponMapper;
    private final CouponService couponService;

    public List<UserCoupon> findByUserId(Long userId) {
        userCouponMapper.expireCoupons();
        return userCouponMapper.findByUserId(userId);
    }

    public List<UserCoupon> findByUserIdAndStatus(Long userId, Integer status) {
        userCouponMapper.expireCoupons();
        return userCouponMapper.findByUserIdAndStatus(userId, status);
    }

    public List<UserCoupon> findAvailableByUserId(Long userId, BigDecimal amount) {
        userCouponMapper.expireCoupons();
        return userCouponMapper.findAvailableByUserId(userId, amount);
    }

    public boolean hasReceived(Long userId, Long couponId) {
        return userCouponMapper.countByUserIdAndCouponId(userId, couponId) > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public UserCoupon receiveCoupon(Long userId, Long couponId) {
        if (hasReceived(userId, couponId)) {
            throw new RuntimeException("您已经领取过该优惠券");
        }

        Coupon coupon = couponService.findById(couponId);
        if (coupon == null) {
            throw new RuntimeException("优惠券不存在");
        }
        if (coupon.getStatus() != 1) {
            throw new RuntimeException("优惠券已下架");
        }
        if (coupon.getReceiveType() != 2) {
            throw new RuntimeException("该优惠券不支持自助领取");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(coupon.getStartTime())) {
            throw new RuntimeException("优惠券尚未开始领取");
        }
        if (now.isAfter(coupon.getEndTime())) {
            throw new RuntimeException("优惠券已过期");
        }
        if (coupon.getReceivedCount() >= coupon.getTotalCount()) {
            throw new RuntimeException("优惠券已被领完");
        }

        boolean success = couponService.increaseReceivedCount(couponId, coupon.getVersion());
        if (!success) {
            throw new RuntimeException("领取失败，请重试");
        }

        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(couponId);
        userCoupon.setCouponName(coupon.getName());
        userCoupon.setType(coupon.getType());
        userCoupon.setValue(coupon.getValue());
        userCoupon.setMinAmount(coupon.getMinAmount());
        userCoupon.setReceiveTime(now);
        userCoupon.setExpireTime(coupon.getEndTime());
        userCouponMapper.insert(userCoupon);

        log.info("用户领取优惠券成功: userId={}, couponId={}, userCouponId={}",
                userId, couponId, userCoupon.getId());
        return userCoupon;
    }

    @Transactional(rollbackFor = Exception.class)
    public void grantCoupon(Long userId, Long couponId) {
        Coupon coupon = couponService.findById(couponId);
        if (coupon == null) {
            throw new RuntimeException("优惠券不存在");
        }

        if (hasReceived(userId, couponId)) {
            log.warn("用户已领取该优惠券，跳过发放: userId={}, couponId={}", userId, couponId);
            return;
        }

        if (coupon.getReceivedCount() >= coupon.getTotalCount()) {
            throw new RuntimeException("优惠券数量不足");
        }

        boolean success = couponService.increaseReceivedCount(couponId, coupon.getVersion());
        if (!success) {
            throw new RuntimeException("发放失败，请重试");
        }

        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(couponId);
        userCoupon.setCouponName(coupon.getName());
        userCoupon.setType(coupon.getType());
        userCoupon.setValue(coupon.getValue());
        userCoupon.setMinAmount(coupon.getMinAmount());
        userCoupon.setReceiveTime(LocalDateTime.now());
        userCoupon.setExpireTime(coupon.getEndTime());
        userCouponMapper.insert(userCoupon);

        log.info("管理员发放优惠券成功: userId={}, couponId={}", userId, couponId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void useCoupon(Long userCouponId, Long orderId) {
        UserCoupon userCoupon = userCouponMapper.findById(userCouponId);
        if (userCoupon == null) {
            throw new RuntimeException("优惠券不存在");
        }
        if (userCoupon.getStatus() != 0) {
            throw new RuntimeException("优惠券状态异常");
        }

        int affected = userCouponMapper.useCoupon(userCouponId, orderId);
        if (affected == 0) {
            throw new RuntimeException("优惠券使用失败");
        }

        couponService.increaseUsedCount(userCoupon.getCouponId());
        log.info("优惠券使用成功: userCouponId={}, orderId={}", userCouponId, orderId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void returnCoupon(Long userCouponId) {
        UserCoupon userCoupon = userCouponMapper.findById(userCouponId);
        if (userCoupon == null) {
            return;
        }
        if (userCoupon.getStatus() != 1) {
            return;
        }

        int affected = userCouponMapper.returnCoupon(userCouponId);
        if (affected > 0) {
            couponService.decreaseUsedCount(userCoupon.getCouponId());
            log.info("优惠券退回成功: userCouponId={}", userCouponId);
        }
    }

    public BigDecimal calculateDiscount(Long userCouponId, BigDecimal amount) {
        UserCoupon userCoupon = userCouponMapper.findById(userCouponId);
        if (userCoupon == null) {
            return BigDecimal.ZERO;
        }
        if (userCoupon.getStatus() != 0) {
            return BigDecimal.ZERO;
        }
        if (amount.compareTo(userCoupon.getMinAmount()) < 0) {
            return BigDecimal.ZERO;
        }

        if (userCoupon.getType() == 1) {
            return userCoupon.getValue();
        } else if (userCoupon.getType() == 2) {
            BigDecimal discountAmount = amount.multiply(BigDecimal.ONE.subtract(userCoupon.getValue()));
            return discountAmount;
        }
        return BigDecimal.ZERO;
    }
}
