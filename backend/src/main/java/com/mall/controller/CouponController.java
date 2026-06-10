package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.CouponCreateDTO;
import com.mall.dto.CouponDistributeDTO;
import com.mall.entity.Coupon;
import com.mall.mapper.CouponMapper;
import com.mall.service.CouponService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/coupon")
@RequiredArgsConstructor
public class CouponController {

    private final CouponMapper couponMapper;
    private final CouponService couponService;

    @PostMapping("/create")
    public Result<?> create(@Valid @RequestBody CouponCreateDTO dto) {
        if (dto.getEndTime().isBefore(dto.getStartTime()) || dto.getEndTime().isEqual(dto.getStartTime())) {
            return Result.error("结束时间必须晚于开始时间");
        }
        if (dto.getType() == 2 && (dto.getValue().compareTo(BigDecimal.ONE) < 0 || dto.getValue().compareTo(new BigDecimal("9.9")) > 0)) {
            return Result.error("折扣率应在1.0~9.9之间");
        }
        Coupon coupon = new Coupon();
        coupon.setName(dto.getName());
        coupon.setType(dto.getType());
        coupon.setValue(dto.getValue());
        coupon.setMinAmount(dto.getMinAmount());
        coupon.setTotalCount(dto.getTotalCount());
        coupon.setIssuedCount(0);
        coupon.setReceiveLimit(dto.getReceiveLimit());
        coupon.setDistributeType(dto.getDistributeType());
        coupon.setStartTime(dto.getStartTime());
        coupon.setEndTime(dto.getEndTime());
        coupon.setStatus(1);
        couponMapper.insert(coupon);
        log.info("创建优惠券成功: id={}, name={}", coupon.getId(), coupon.getName());
        return Result.ok(coupon);
    }

    @PutMapping("/update")
    public Result<?> update(@RequestBody Coupon coupon) {
        Coupon existing = couponMapper.findById(coupon.getId());
        if (existing == null) {
            return Result.error("优惠券不存在");
        }
        if (existing.getIssuedCount() > 0) {
            coupon.setIssuedCount(existing.getIssuedCount());
        }
        couponMapper.update(coupon);
        log.info("更新优惠券成功: id={}", coupon.getId());
        return Result.ok(null);
    }

    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        Coupon existing = couponMapper.findById(id);
        if (existing == null) {
            return Result.error("优惠券不存在");
        }
        if (existing.getIssuedCount() > 0) {
            return Result.error("已有用户领取的优惠券不能删除，请禁用");
        }
        couponMapper.deleteById(id);
        log.info("删除优惠券成功: id={}", id);
        return Result.ok(null);
    }

    @GetMapping("/list")
    public Result<?> list() {
        List<Coupon> coupons = couponMapper.findAll();
        return Result.ok(coupons);
    }

    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        Coupon coupon = couponMapper.findById(id);
        if (coupon == null) {
            return Result.error("优惠券不存在");
        }
        return Result.ok(coupon);
    }

    @PostMapping("/distribute")
    public Result<?> distribute(@Valid @RequestBody CouponDistributeDTO dto) {
        try {
            couponService.distributeCoupon(dto.getCouponId(), dto.getUserIds());
            return Result.ok(null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/claimable")
    public Result<?> claimable() {
        List<Coupon> coupons = couponMapper.findClaimable();
        return Result.ok(coupons);
    }

    @PutMapping("/toggle-status/{id}")
    public Result<?> toggleStatus(@PathVariable Long id) {
        Coupon coupon = couponMapper.findById(id);
        if (coupon == null) {
            return Result.error("优惠券不存在");
        }
        coupon.setStatus(coupon.getStatus() == 1 ? 0 : 1);
        couponMapper.update(coupon);
        log.info("切换优惠券状态: id={}, status={}", id, coupon.getStatus());
        return Result.ok(null);
    }
}
