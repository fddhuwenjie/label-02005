package com.mall.controller;

import com.mall.common.Result;
import com.mall.entity.*;
import com.mall.mapper.CartMapper;
import com.mall.mapper.CouponMapper;
import com.mall.mapper.OrderMapper;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.UserCouponMapper;
import com.mall.service.CouponService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderMapper orderMapper;
    private final CartMapper cartMapper;
    private final ProductMapper productMapper;
    private final UserCouponMapper userCouponMapper;
    private final CouponMapper couponMapper;
    private final CouponService couponService;

    @PostMapping("/checkout")
    public Result<?> checkout(@RequestParam(required = false) Long couponId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("用户下单请求: userId={}, couponId={}", user.getId(), couponId);
        List<Cart> cartItems = cartMapper.findByUserId(user.getId());
        if (cartItems == null || cartItems.isEmpty()) {
            log.warn("下单失败: userId={}, 原因=购物车为空", user.getId());
            return Result.error("购物车为空，无法下单");
        }

        for (Cart item : cartItems) {
            Product product = productMapper.findById(item.getProductId());
            if (product == null) {
                log.warn("下单失败: productId={} 不存在", item.getProductId());
                return Result.error("商品不存在: " + item.getProductId());
            }
            if (product.getStock() < item.getQuantity()) {
                log.warn("下单失败: productId={}, 库存不足, stock={}, requested={}",
                        item.getProductId(), product.getStock(), item.getQuantity());
                return Result.error("库存不足，无法下单。商品「" + product.getName() + "」仅剩 " + product.getStock() + " 件");
            }
        }

        for (Cart item : cartItems) {
            int affected = productMapper.decreaseStock(item.getProductId(), item.getQuantity());
            if (affected == 0) {
                log.warn("下单失败: productId={} 库存扣减失败（可能已被其他订单抢购）", item.getProductId());
                return Result.error("库存不足，商品已被其他用户抢购，请刷新页面重试");
            }
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (Cart item : cartItems) {
            if (item.getProduct() != null) {
                totalAmount = totalAmount.add(
                    item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                );
            }
        }

        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal payAmount = totalAmount;
        Long usedCouponId = null;

        if (couponId != null) {
            UserCoupon userCoupon = userCouponMapper.findByUserAndCoupon(user.getId(), couponId);
            if (userCoupon == null || userCoupon.getStatus() != 0) {
                return Result.error("优惠券不可用");
            }
            Coupon coupon = couponMapper.findById(couponId);
            if (coupon == null || coupon.getStatus() != 1) {
                return Result.error("优惠券不可用");
            }
            LocalDateTime now = LocalDateTime.now();
            if (now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
                return Result.error("优惠券已过期");
            }
            if (totalAmount.compareTo(coupon.getMinAmount()) < 0) {
                return Result.error("未达到优惠券使用门槛");
            }
            discountAmount = couponService.calculateDiscount(coupon, totalAmount);
            if (discountAmount.compareTo(totalAmount) >= 0) {
                discountAmount = totalAmount.subtract(new BigDecimal("0.01"));
            }
            payAmount = totalAmount.subtract(discountAmount);
            usedCouponId = couponId;
            log.info("使用优惠券: couponId={}, discountAmount={}, payAmount={}", couponId, discountAmount, payAmount);
        }

        OrderInfo order = new OrderInfo();
        order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        order.setUserId(user.getId());
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(discountAmount);
        order.setPayAmount(payAmount);
        order.setCouponId(usedCouponId);
        order.setStatus(0);
        orderMapper.insertOrder(order);
        log.info("订单创建成功: userId={}, orderId={}, orderNo={}, totalAmount={}, discountAmount={}, payAmount={}",
                user.getId(), order.getId(), order.getOrderNo(), totalAmount, discountAmount, payAmount);

        for (Cart item : cartItems) {
            if (item.getProduct() != null) {
                OrderItem orderItem = new OrderItem();
                orderItem.setOrderId(order.getId());
                orderItem.setProductId(item.getProductId());
                orderItem.setProductName(item.getProduct().getName());
                orderItem.setProductImage(item.getProduct().getImage());
                orderItem.setPrice(item.getProduct().getPrice());
                orderItem.setQuantity(item.getQuantity());
                orderMapper.insertOrderItem(orderItem);
            }
        }
        log.info("订单明细创建完成: orderId={}, itemCount={}", order.getId(), cartItems.size());

        if (usedCouponId != null) {
            UserCoupon userCoupon = userCouponMapper.findByUserAndCoupon(user.getId(), usedCouponId);
            if (userCoupon != null) {
                userCouponMapper.updateStatus(userCoupon.getId(), 1, order.getId());
                log.info("优惠券已核销: userCouponId={}, orderId={}", userCoupon.getId(), order.getId());
            }
        }

        cartMapper.deleteByUserId(user.getId());
        log.info("购物车已清空: userId={}", user.getId());

        return Result.ok(order);
    }

    @GetMapping("/list")
    public Result<?> list(HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.debug("查询订单列表: userId={}", user.getId());
        return Result.ok(orderMapper.findByUserId(user.getId()));
    }

    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.debug("查询订单详情: userId={}, orderId={}", user.getId(), id);
        OrderInfo order = orderMapper.findById(id);
        if (order == null) {
            log.warn("订单查询失败: orderId={} 不存在", id);
            return Result.error("订单不存在");
        }
        if (!order.getUserId().equals(user.getId())) {
            log.warn("越权查看订单: userId={}, orderId={}, ownerId={}", user.getId(), id, order.getUserId());
            return Result.error("无权查看他人的订单");
        }
        return Result.ok(order);
    }

    @GetMapping("/hasPurchased/{productId}")
    public Result<?> hasPurchased(@PathVariable Long productId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        int count = orderMapper.countByUserAndProduct(user.getId(), productId);
        log.debug("检查购买记录: userId={}, productId={}, hasPurchased={}", user.getId(), productId, count > 0);
        return Result.ok(count > 0);
    }

    @PutMapping("/cancel/{id}")
    public Result<?> cancel(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        OrderInfo order = orderMapper.findById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }
        if (!order.getUserId().equals(user.getId())) {
            return Result.error("无权操作他人的订单");
        }
        if (order.getStatus() != 0) {
            return Result.error("只能取消待付款订单");
        }
        orderMapper.updateStatus(id, 4);
        log.info("订单已取消: orderId={}", id);

        if (order.getCouponId() != null) {
            UserCoupon userCoupon = userCouponMapper.findByUserAndCoupon(user.getId(), order.getCouponId());
            if (userCoupon != null && userCoupon.getStatus() == 1) {
                userCouponMapper.returnCoupon(userCoupon.getId());
                log.info("优惠券已退回: userCouponId={}", userCoupon.getId());
            }
        }

        return Result.ok(null);
    }
}
