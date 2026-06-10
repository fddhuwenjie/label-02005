package com.mall.mapper;

import com.mall.entity.UserCoupon;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface UserCouponMapper {
    UserCoupon findById(@Param("id") Long id);
    /** 查询用户某状态下的优惠券（含模板信息） */
    List<UserCoupon> findByUserIdAndStatus(@Param("userId") Long userId, @Param("status") Integer status);
    /** 查询用户全部优惠券（含模板信息） */
    List<UserCoupon> findByUserId(@Param("userId") Long userId);
    /** 检查用户是否已领取该优惠券（任意状态） */
    int countByUserAndCoupon(@Param("userId") Long userId, @Param("couponId") Long couponId);
    void insert(UserCoupon userCoupon);
    /** 更新状态 + 订单关联（用于锁定、使用、退回等流转） */
    int updateStatusAndOrder(@Param("id") Long id,
                             @Param("expectedStatus") Integer expectedStatus,
                             @Param("newStatus") Integer newStatus,
                             @Param("orderId") Long orderId);
    /** 根据订单ID查询用户优惠券 */
    List<UserCoupon> findByOrderId(@Param("orderId") Long orderId);
    /** 系统过期扫描更新 */
    int markExpired();
}
