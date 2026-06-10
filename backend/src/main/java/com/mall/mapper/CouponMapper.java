package com.mall.mapper;

import com.mall.entity.Coupon;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CouponMapper {
    void insert(Coupon coupon);
    void update(Coupon coupon);
    void deleteById(@Param("id") Long id);
    Coupon findById(@Param("id") Long id);
    List<Coupon> findAll();
    List<Coupon> findClaimable();
    int increaseIssuedCount(@Param("id") Long id);
    int countByUserAndCoupon(@Param("userId") Long userId, @Param("couponId") Long couponId);
}
