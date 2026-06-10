package com.mall.controller;

import com.mall.common.Result;
import com.mall.entity.*;
import com.mall.mapper.CartMapper;
import com.mall.mapper.OrderMapper;
import com.mall.mapper.ProductMapper;
import com.mall.service.CouponService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 订单控制器
 * 提供购物车下单、订单列表查询、支付、取消等功能。
 */
@Slf4j
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderMapper orderMapper;
    private final CartMapper cartMapper;
    private final ProductMapper productMapper;
    private final CouponService couponService;

    /**
     * 购物车下单：可选传入 userCouponId 使用优惠券，金额由后端重新计算。
     */
    @PostMapping("/checkout")
    @Transactional(rollbackFor = Exception.class)
    public Result<?> checkout(@RequestBody(required = false) Map<String, Object> body, HttpSession session) {
        User user = (User) session.getAttribute("user");
        Long userCouponId = null;
        if (body != null && body.get("userCouponId") != null) {
            userCouponId = Long.valueOf(body.get("userCouponId").toString());
        }
        log.info("用户下单请求: userId={}, userCouponId={}", user.getId(), userCouponId);

        List<Cart> cartItems = cartMapper.findByUserId(user.getId());
        if (cartItems == null || cartItems.isEmpty()) {
            return Result.error("购物车为空，无法下单");
        }

        // 校验库存
        for (Cart item : cartItems) {
            Product product = productMapper.findById(item.getProductId());
            if (product == null) return Result.error("商品不存在: " + item.getProductId());
            if (product.getStock() < item.getQuantity()) {
                return Result.error("库存不足，无法下单。商品「" + product.getName() + "」仅剩 " + product.getStock() + " 件");
            }
        }
        // 扣减库存
        for (Cart item : cartItems) {
            int affected = productMapper.decreaseStock(item.getProductId(), item.getQuantity());
            if (affected == 0) {
                throw new RuntimeException("库存不足，商品已被其他用户抢购，请刷新页面重试");
            }
        }

        // 后端重新计算订单原始金额
        BigDecimal originalAmount = BigDecimal.ZERO;
        for (Cart item : cartItems) {
            if (item.getProduct() != null) {
                originalAmount = originalAmount.add(
                    item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                );
            }
        }

        // 创建订单（先用占位金额）
        OrderInfo order = new OrderInfo();
        order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        order.setUserId(user.getId());
        order.setOriginalAmount(originalAmount);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setTotalAmount(originalAmount);
        order.setStatus(0);
        order.setUserCouponId(null);
        orderMapper.insertOrder(order);

        // 锁定优惠券并计算优惠金额
        if (userCouponId != null) {
            BigDecimal discount = couponService.lockForOrder(user.getId(), userCouponId, order.getId(), originalAmount);
            BigDecimal payable = originalAmount.subtract(discount).max(BigDecimal.ZERO);
            order.setDiscountAmount(discount);
            order.setTotalAmount(payable);
            order.setUserCouponId(userCouponId);
            orderMapper.updateAmount(order.getId(), discount, payable, userCouponId);
        }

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

        cartMapper.deleteByUserId(user.getId());
        log.info("订单创建成功: orderId={}, orderNo={}, total={}, discount={}",
                order.getId(), order.getOrderNo(), order.getTotalAmount(), order.getDiscountAmount());
        return Result.ok(order);
    }

    /** 当前用户订单列表 */
    @GetMapping("/list")
    public Result<?> list(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return Result.ok(orderMapper.findByUserId(user.getId()));
    }

    /** 订单详情 */
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        OrderInfo order = orderMapper.findById(id);
        if (order == null) return Result.error("订单不存在");
        if (!order.getUserId().equals(user.getId())) return Result.error("无权查看他人的订单");
        return Result.ok(order);
    }

    /** 检查购买记录 */
    @GetMapping("/hasPurchased/{productId}")
    public Result<?> hasPurchased(@PathVariable Long productId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        return Result.ok(orderMapper.countByUserAndProduct(user.getId(), productId) > 0);
    }

    /**
     * 模拟支付：将订单从待付款（0）置为已付款（1），并核销优惠券。
     */
    @PostMapping("/pay/{id}")
    @Transactional(rollbackFor = Exception.class)
    public Result<?> pay(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        OrderInfo order = orderMapper.findById(id);
        if (order == null) return Result.error("订单不存在");
        if (!order.getUserId().equals(user.getId())) return Result.error("无权操作他人的订单");
        if (order.getStatus() != 0) return Result.error("订单状态不可支付");
        int n = orderMapper.updateStatus(id, 0, 1);
        if (n == 0) return Result.error("订单状态已变更，请刷新");
        couponService.consumeByOrder(id);
        log.info("订单支付成功: orderId={}", id);
        return Result.ok(null);
    }

    /**
     * 取消订单：仅待付款（0）可取消，状态置为已取消（4），优惠券自动退回，库存回滚。
     */
    @PostMapping("/cancel/{id}")
    @Transactional(rollbackFor = Exception.class)
    public Result<?> cancel(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        OrderInfo order = orderMapper.findById(id);
        if (order == null) return Result.error("订单不存在");
        if (!order.getUserId().equals(user.getId())) return Result.error("无权操作他人的订单");
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            return Result.error("当前订单状态不可取消");
        }
        int n = orderMapper.updateStatus(id, order.getStatus(), 4);
        if (n == 0) return Result.error("订单状态已变更，请刷新");
        // 退回优惠券
        couponService.refundByOrder(id);
        // 恢复库存
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                productMapper.increaseStock(item.getProductId(), item.getQuantity());
            }
        }
        log.info("订单已取消: orderId={}", id);
        return Result.ok(null);
    }
}
