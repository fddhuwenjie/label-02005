package com.mall.mapper;

import com.mall.entity.Coupon;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CouponMapper {
    Coupon findById(@Param("id") Long id);
    List<Coupon> findAll();
    List<Coupon> findAvailable();
    List<Coupon> findAutoReceive();
    void insert(Coupon coupon);
    void update(Coupon coupon);
    void deleteById(@Param("id") Long id);
    int incrementTakeCount(@Param("id") Long id);
    int incrementUsedCount(@Param("id") Long id);
    int decrementUsedCount(@Param("id") Long id);
}
