package com.mall.mapper;

import com.mall.entity.Coupon;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CouponMapper {
    List<Coupon> findAll();
    Coupon findById(@Param("id") Long id);
    /** 用户端可领取列表：启用、未过期、未售罄、自动领取 */
    List<Coupon> findClaimable();
    void insert(Coupon coupon);
    void update(Coupon coupon);
    void deleteById(@Param("id") Long id);
    /** 启用/禁用 */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 乐观锁增加已发放数量，仅当 issuedCount < totalCount 且 version 匹配时成功。
     * @return 影响行数，0 表示并发冲突或已售罄。
     */
    int incrementIssuedCount(@Param("id") Long id, @Param("version") Integer version);
}
