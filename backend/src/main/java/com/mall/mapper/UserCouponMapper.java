package com.mall.mapper;

import com.mall.entity.UserCoupon;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface UserCouponMapper {
    void insert(UserCoupon userCoupon);
    UserCoupon findById(@Param("id") Long id);
    List<UserCoupon> findByUserId(@Param("userId") Long userId);
    List<UserCoupon> findAvailableByUserId(@Param("userId") Long userId, @Param("totalAmount") java.math.BigDecimal totalAmount);
    UserCoupon findByUserAndCoupon(@Param("userId") Long userId, @Param("couponId") Long couponId);
    void updateStatus(@Param("id") Long id, @Param("status") Integer status, @Param("orderId") Long orderId);
    void returnCoupon(@Param("id") Long id);
    void expireCoupons();
}
