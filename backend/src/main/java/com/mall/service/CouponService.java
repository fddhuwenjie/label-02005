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
import java.util.ArrayList;
import java.util.List;

/**
 * 优惠券业务服务
 * 封装领取（乐观锁防超发）、订单核销/退回、优惠金额计算等核心逻辑。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;

    /** 优惠券类型 */
    public static final int TYPE_FULL_REDUCTION = 1;
    public static final int TYPE_DISCOUNT = 2;
    /** 用户优惠券状态 */
    public static final int UC_UNUSED = 0;
    public static final int UC_LOCKED = 1;
    public static final int UC_USED = 2;
    public static final int UC_EXPIRED = 3;
    /** 发放方式 */
    public static final int DIST_MANUAL = 1;
    public static final int DIST_AUTO = 2;

    /**
     * 用户领取优惠券：使用 @Transactional + 乐观锁保证发放数量不超发，每张券每人限领一次。
     * @return 领取成功返回 UserCoupon，失败返回 null（具体原因抛 RuntimeException）
     */
    @Transactional(rollbackFor = Exception.class)
    public UserCoupon claim(Long userId, Long couponId) {
        Coupon coupon = couponMapper.findById(couponId);
        if (coupon == null) {
            throw new IllegalArgumentException("优惠券不存在");
        }
        if (coupon.getStatus() == null || coupon.getStatus() != 1) {
            throw new IllegalStateException("优惠券已禁用");
        }
        LocalDateTime now = LocalDateTime.now();
        if (coupon.getStartTime().isAfter(now) || coupon.getEndTime().isBefore(now)) {
            throw new IllegalStateException("优惠券不在有效期内");
        }
        // 每人限领校验（每张券每人限领一次）
        int already = userCouponMapper.countByUserAndCoupon(userId, couponId);
        if (already >= (coupon.getReceiveLimit() == null ? 1 : coupon.getReceiveLimit())) {
            throw new IllegalStateException("您已领取过该优惠券");
        }
        if (coupon.getIssuedCount() >= coupon.getTotalCount()) {
            throw new IllegalStateException("优惠券已被领完");
        }
        // 乐观锁：仅当版本号匹配且未售罄才成功
        int affected = couponMapper.incrementIssuedCount(coupon.getId(), coupon.getVersion());
        if (affected == 0) {
            log.warn("领取优惠券失败（并发或售罄）: userId={}, couponId={}, version={}",
                    userId, couponId, coupon.getVersion());
            throw new IllegalStateException("优惠券已被领完，请稍后再试");
        }
        UserCoupon uc = new UserCoupon();
        uc.setUserId(userId);
        uc.setCouponId(couponId);
        uc.setStatus(UC_UNUSED);
        userCouponMapper.insert(uc);
        log.info("用户领取优惠券成功: userId={}, couponId={}, ucId={}", userId, couponId, uc.getId());
        return uc;
    }

    /**
     * 管理员手动发放：循环对每个用户调用 claim（独立的事务保证原子性）
     * @return 成功发放数量
     */
    public int distribute(Long couponId, List<Long> userIds) {
        int success = 0;
        for (Long uid : userIds) {
            try {
                claim(uid, couponId);
                success++;
            } catch (Exception e) {
                log.warn("手动发放优惠券失败: userId={}, couponId={}, reason={}", uid, couponId, e.getMessage());
            }
        }
        return success;
    }

    /**
     * 计算优惠券对订单的优惠金额
     * @return 优惠金额（BigDecimal，精度2位）
     */
    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal orderAmount) {
        if (coupon == null || orderAmount == null) return BigDecimal.ZERO;
        // 校验门槛
        if (coupon.getMinAmount() != null && orderAmount.compareTo(coupon.getMinAmount()) < 0) {
            return BigDecimal.ZERO;
        }
        if (coupon.getType() == TYPE_FULL_REDUCTION) {
            // 满减：直接抵扣面额，但不超过订单金额
            BigDecimal d = coupon.getValue();
            return d.compareTo(orderAmount) > 0 ? orderAmount : d.setScale(2, RoundingMode.HALF_UP);
        } else if (coupon.getType() == TYPE_DISCOUNT) {
            // 折扣券：value 表示折扣（如9表示9折），优惠金额 = 订单金额 * (10 - value) / 10
            BigDecimal v = coupon.getValue();
            BigDecimal discount = orderAmount
                    .multiply(BigDecimal.TEN.subtract(v))
                    .divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP);
            return discount.max(BigDecimal.ZERO);
        }
        return BigDecimal.ZERO;
    }

    /**
     * 查询当前订单（指定金额）下用户可用的优惠券，并计算每张的优惠金额。
     */
    public List<UserCoupon> findUsableForOrder(Long userId, BigDecimal orderAmount) {
        List<UserCoupon> list = userCouponMapper.findByUserIdAndStatus(userId, UC_UNUSED);
        List<UserCoupon> usable = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (UserCoupon uc : list) {
            Coupon c = uc.getCoupon();
            if (c == null) continue;
            if (c.getStartTime() != null && c.getStartTime().isAfter(now)) continue;
            if (c.getEndTime() != null && c.getEndTime().isBefore(now)) continue;
            if (c.getMinAmount() != null && orderAmount.compareTo(c.getMinAmount()) < 0) continue;
            uc.setDiscountAmount(calculateDiscount(c, orderAmount));
            usable.add(uc);
        }
        return usable;
    }

    /**
     * 下单时锁定优惠券（0 -> 1）
     * @return 实际优惠金额，未指定优惠券返回 0
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal lockForOrder(Long userId, Long userCouponId, Long orderId, BigDecimal orderAmount) {
        if (userCouponId == null) return BigDecimal.ZERO;
        UserCoupon uc = userCouponMapper.findById(userCouponId);
        if (uc == null || !uc.getUserId().equals(userId)) {
            throw new IllegalArgumentException("优惠券不存在或不属于当前用户");
        }
        if (uc.getStatus() != UC_UNUSED) {
            throw new IllegalStateException("优惠券状态异常，无法使用");
        }
        Coupon c = uc.getCoupon();
        BigDecimal discount = calculateDiscount(c, orderAmount);
        if (discount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("订单不满足优惠券使用门槛");
        }
        int n = userCouponMapper.updateStatusAndOrder(userCouponId, UC_UNUSED, UC_LOCKED, orderId);
        if (n == 0) {
            throw new IllegalStateException("优惠券已被使用，请刷新重试");
        }
        log.info("锁定优惠券: userId={}, ucId={}, orderId={}, discount={}", userId, userCouponId, orderId, discount);
        return discount;
    }

    /**
     * 支付成功核销订单关联的所有优惠券（1 -> 2）
     */
    @Transactional(rollbackFor = Exception.class)
    public void consumeByOrder(Long orderId) {
        List<UserCoupon> list = userCouponMapper.findByOrderId(orderId);
        for (UserCoupon uc : list) {
            if (uc.getStatus() == UC_LOCKED) {
                userCouponMapper.updateStatusAndOrder(uc.getId(), UC_LOCKED, UC_USED, orderId);
                log.info("核销优惠券: ucId={}, orderId={}", uc.getId(), orderId);
            }
        }
    }

    /**
     * 取消订单退回所关联的优惠券（1 -> 0 或 2 -> 0），订单关联清空
     */
    @Transactional(rollbackFor = Exception.class)
    public void refundByOrder(Long orderId) {
        List<UserCoupon> list = userCouponMapper.findByOrderId(orderId);
        for (UserCoupon uc : list) {
            if (uc.getStatus() == UC_LOCKED || uc.getStatus() == UC_USED) {
                userCouponMapper.updateStatusAndOrder(uc.getId(), uc.getStatus(), UC_UNUSED, null);
                log.info("退回优惠券: ucId={}, orderId={}", uc.getId(), orderId);
            }
        }
    }
}
