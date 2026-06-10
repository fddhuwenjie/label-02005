package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.CouponDTO;
import com.mall.entity.Coupon;
import com.mall.entity.User;
import com.mall.entity.UserCoupon;
import com.mall.mapper.CouponMapper;
import com.mall.mapper.UserCouponMapper;
import com.mall.service.CouponService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 优惠券控制器
 * - 后台：列表/创建/更新/删除/启停/手动发放
 * - 用户：可领取列表/领取/我的优惠券（按状态）/订单可用列表
 */
@Slf4j
@RestController
@RequestMapping("/api/coupon")
@RequiredArgsConstructor
public class CouponController {

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final CouponService couponService;

    /** 后台：优惠券列表 */
    @GetMapping("/list")
    public Result<?> list() {
        return Result.ok(couponMapper.findAll());
    }

    /** 后台：详情 */
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        Coupon c = couponMapper.findById(id);
        if (c == null) return Result.error("优惠券不存在");
        return Result.ok(c);
    }

    /** 后台：创建 */
    @PostMapping("/create")
    public Result<?> create(@RequestBody CouponDTO dto) {
        log.info("创建优惠券: name={}, type={}", dto.getName(), dto.getType());
        String err = validate(dto);
        if (err != null) return Result.error(err);

        Coupon c = new Coupon();
        c.setName(dto.getName());
        c.setType(dto.getType());
        c.setValue(dto.getValue());
        c.setMinAmount(dto.getMinAmount() == null ? BigDecimal.ZERO : dto.getMinAmount());
        c.setTotalCount(dto.getTotalCount());
        c.setReceiveLimit(dto.getReceiveLimit() == null ? 1 : dto.getReceiveLimit());
        c.setDistributeType(dto.getDistributeType());
        c.setStartTime(dto.getStartTime());
        c.setEndTime(dto.getEndTime());
        couponMapper.insert(c);
        return Result.ok(c);
    }

    /** 后台：更新 */
    @PutMapping("/update")
    public Result<?> update(@RequestBody CouponDTO dto) {
        if (dto.getId() == null) return Result.error("ID 不能为空");
        Coupon exists = couponMapper.findById(dto.getId());
        if (exists == null) return Result.error("优惠券不存在");
        String err = validate(dto);
        if (err != null) return Result.error(err);

        exists.setName(dto.getName());
        exists.setType(dto.getType());
        exists.setValue(dto.getValue());
        exists.setMinAmount(dto.getMinAmount() == null ? BigDecimal.ZERO : dto.getMinAmount());
        exists.setTotalCount(dto.getTotalCount());
        exists.setReceiveLimit(dto.getReceiveLimit() == null ? 1 : dto.getReceiveLimit());
        exists.setDistributeType(dto.getDistributeType());
        exists.setStartTime(dto.getStartTime());
        exists.setEndTime(dto.getEndTime());
        couponMapper.update(exists);
        return Result.ok(exists);
    }

    /** 后台：删除 */
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        couponMapper.deleteById(id);
        return Result.ok(null);
    }

    /** 后台：启停切换 */
    @PutMapping("/toggle-status/{id}")
    public Result<?> toggleStatus(@PathVariable Long id) {
        Coupon c = couponMapper.findById(id);
        if (c == null) return Result.error("优惠券不存在");
        int newStatus = (c.getStatus() != null && c.getStatus() == 1) ? 0 : 1;
        couponMapper.updateStatus(id, newStatus);
        return Result.ok(newStatus);
    }

    /** 后台：手动发放给指定用户 */
    @PostMapping("/distribute")
    public Result<?> distribute(@RequestBody CouponDTO dto) {
        if (dto.getCouponId() == null || dto.getUserIds() == null || dto.getUserIds().isEmpty()) {
            return Result.error("参数不完整");
        }
        int n = couponService.distribute(dto.getCouponId(), dto.getUserIds());
        Map<String, Object> data = new HashMap<>();
        data.put("success", n);
        data.put("total", dto.getUserIds().size());
        return Result.ok(data);
    }

    /** 用户：可领取的优惠券列表（自动发放类型 + 启用 + 在有效期 + 未售罄） */
    @GetMapping("/claimable")
    public Result<?> claimable() {
        return Result.ok(couponMapper.findClaimable());
    }

    /** 用户：领取优惠券 */
    @PostMapping("/claim/{couponId}")
    public Result<?> claim(@PathVariable Long couponId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        try {
            UserCoupon uc = couponService.claim(user.getId(), couponId);
            return Result.ok(uc);
        } catch (Exception e) {
            log.warn("领取优惠券失败: userId={}, couponId={}, msg={}", user.getId(), couponId, e.getMessage());
            return Result.error(e.getMessage());
        }
    }

    /** 用户：我的优惠券（按状态：0/2/3） */
    @GetMapping("/my")
    public Result<?> my(@RequestParam(required = false) Integer status, HttpSession session) {
        User user = (User) session.getAttribute("user");
        List<UserCoupon> list;
        if (status != null) {
            list = userCouponMapper.findByUserIdAndStatus(user.getId(), status);
        } else {
            list = userCouponMapper.findByUserId(user.getId());
        }
        return Result.ok(list);
    }

    /**
     * 用户：根据当前订单金额查询可用优惠券（含计算后的优惠金额）
     */
    @GetMapping("/usable")
    public Result<?> usable(@RequestParam BigDecimal orderAmount, HttpSession session) {
        User user = (User) session.getAttribute("user");
        return Result.ok(couponService.findUsableForOrder(user.getId(), orderAmount));
    }

    private String validate(CouponDTO dto) {
        if (dto.getName() == null || dto.getName().trim().isEmpty()) return "名称不能为空";
        if (dto.getType() == null || (dto.getType() != 1 && dto.getType() != 2)) return "类型不正确";
        if (dto.getValue() == null || dto.getValue().compareTo(BigDecimal.ZERO) <= 0) return "面额/折扣值必须大于0";
        if (dto.getType() == 2 && dto.getValue().compareTo(BigDecimal.TEN) >= 0) return "折扣值需小于10";
        if (dto.getTotalCount() == null || dto.getTotalCount() <= 0) return "发放总量必须大于0";
        if (dto.getDistributeType() == null || (dto.getDistributeType() != 1 && dto.getDistributeType() != 2))
            return "发放方式不正确";
        if (dto.getStartTime() == null || dto.getEndTime() == null) return "请选择有效期";
        if (dto.getEndTime().isBefore(dto.getStartTime())) return "失效时间不能早于生效时间";
        return null;
    }
}
