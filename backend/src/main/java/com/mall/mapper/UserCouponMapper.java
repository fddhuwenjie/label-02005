package com.mall.mapper;

import com.mall.entity.UserCoupon;
import org.apache.ibatis.annotations.Param;
import java.math.BigDecimal;
import java.util.List;

public interface UserCouponMapper {
    UserCoupon findById(@Param("id") Long id);
    UserCoupon findByUserAndCoupon(@Param("userId") Long userId, @Param("couponId") Long couponId);
    List<UserCoupon> findByUserId(@Param("userId") Long userId, @Param("status") Integer status);
    List<UserCoupon> findAvailableByUserId(@Param("userId") Long userId, @Param("amount") BigDecimal amount);
    void insert(UserCoupon userCoupon);
    void useCoupon(@Param("id") Long id, @Param("orderId") Long orderId);
    void returnCoupon(@Param("id") Long id);
    void expireCoupons();
}
