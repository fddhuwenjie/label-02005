package com.mall.mapper;

import com.mall.entity.UserCoupon;
import org.apache.ibatis.annotations.Param;
import java.math.BigDecimal;
import java.util.List;

public interface UserCouponMapper {
    UserCoupon findById(@Param("id") Long id);

    List<UserCoupon> findByUserId(@Param("userId") Long userId);

    List<UserCoupon> findByUserIdAndStatus(@Param("userId") Long userId, @Param("status") Integer status);

    UserCoupon findByUserIdAndCouponId(@Param("userId") Long userId, @Param("couponId") Long couponId);

    List<UserCoupon> findAvailableByUserId(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    int insert(UserCoupon userCoupon);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int useCoupon(@Param("id") Long id, @Param("orderId") Long orderId);

    int returnCoupon(@Param("id") Long id);

    int countByUserIdAndCouponId(@Param("userId") Long userId, @Param("couponId") Long couponId);

    void expireCoupons();
}
