package com.mall.mapper;

import com.mall.entity.Coupon;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CouponMapper {
    Coupon findById(@Param("id") Long id);

    List<Coupon> findAll();

    List<Coupon> findByStatus(@Param("status") Integer status);

    List<Coupon> findAvailable();

    int insert(Coupon coupon);

    int update(Coupon coupon);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int increaseReceivedCount(@Param("id") Long id, @Param("version") Integer version);

    int increaseUsedCount(@Param("id") Long id);

    int decreaseUsedCount(@Param("id") Long id);
}
