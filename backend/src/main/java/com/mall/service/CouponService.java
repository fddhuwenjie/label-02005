package com.mall.service;

import com.mall.dto.CouponCreateDTO;
import com.mall.entity.Coupon;
import com.mall.mapper.CouponMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponMapper couponMapper;

    public List<Coupon> findAll() {
        return couponMapper.findAll();
    }

    public Coupon findById(Long id) {
        return couponMapper.findById(id);
    }

    public List<Coupon> findAvailable() {
        return couponMapper.findAvailable();
    }

    @Transactional(rollbackFor = Exception.class)
    public Coupon createCoupon(CouponCreateDTO dto) {
        Coupon coupon = new Coupon();
        coupon.setName(dto.getName());
        coupon.setType(dto.getType());
        coupon.setValue(dto.getValue());
        coupon.setMinAmount(dto.getMinAmount());
        coupon.setTotalCount(dto.getTotalCount());
        coupon.setStartTime(dto.getStartTime());
        coupon.setEndTime(dto.getEndTime());
        coupon.setReceiveType(dto.getReceiveType());
        coupon.setStatus(1);
        couponMapper.insert(coupon);
        log.info("创建优惠券成功: couponId={}, name={}", coupon.getId(), coupon.getName());
        return coupon;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        couponMapper.updateStatus(id, status);
        log.info("更新优惠券状态: couponId={}, status={}", id, status);
    }

    public boolean increaseReceivedCount(Long id, Integer version) {
        int affected = couponMapper.increaseReceivedCount(id, version);
        return affected > 0;
    }

    public void increaseUsedCount(Long id) {
        couponMapper.increaseUsedCount(id);
    }

    public void decreaseUsedCount(Long id) {
        couponMapper.decreaseUsedCount(id);
    }
}
