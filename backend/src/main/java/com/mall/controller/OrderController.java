package com.mall.controller;

import com.mall.common.Result;
import com.mall.entity.*;
import com.mall.mapper.CartMapper;
import com.mall.mapper.OrderMapper;
import com.mall.mapper.ProductMapper;
import com.mall.service.UserCouponService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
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
    private final UserCouponService userCouponService;

    @PostMapping("/checkout")
    @Transactional(rollbackFor = Exception.class)
    public Result<?> checkout(@RequestParam(required = false) Long userCouponId,
                              HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("用户下单请求: userId={}, userCouponId={}", user.getId(), userCouponId);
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
                log.warn("下单失败: productId={} 库存扣减失败", item.getProductId());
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
        Long finalCouponId = null;
        if (userCouponId != null) {
            discountAmount = userCouponService.calculateDiscount(userCouponId, totalAmount);
            if (discountAmount.compareTo(BigDecimal.ZERO) > 0) {
                finalCouponId = userCouponId;
            }
        }

        BigDecimal payAmount = totalAmount.subtract(discountAmount);
        if (payAmount.compareTo(BigDecimal.ZERO) < 0) {
            payAmount = BigDecimal.ZERO;
        }

        OrderInfo order = new OrderInfo();
        order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        order.setUserId(user.getId());
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(discountAmount);
        order.setPayAmount(payAmount);
        order.setUserCouponId(finalCouponId);
        order.setStatus(0);
        orderMapper.insertOrder(order);
        log.info("订单创建成功: userId={}, orderId={}, total={}, discount={}, pay={}",
                user.getId(), order.getId(), totalAmount, discountAmount, payAmount);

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

        cartMapper.deleteByUserId(user.getId());
        log.info("购物车已清空: userId={}", user.getId());

        return Result.ok(order);
    }

    @PostMapping("/pay/{id}")
    @Transactional(rollbackFor = Exception.class)
    public Result<?> pay(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("用户支付请求: userId={}, orderId={}", user.getId(), id);

        OrderInfo order = orderMapper.findById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }
        if (!order.getUserId().equals(user.getId())) {
            return Result.error("无权操作他人订单");
        }
        if (order.getStatus() != 0) {
            return Result.error("订单状态不支持支付");
        }

        if (order.getUserCouponId() != null) {
            userCouponService.useCoupon(order.getUserCouponId(), id);
        }

        orderMapper.updateStatus(id, 1);
        log.info("订单支付成功: orderId={}", id);

        return Result.ok("支付成功");
    }

    @PostMapping("/cancel/{id}")
    @Transactional(rollbackFor = Exception.class)
    public Result<?> cancel(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("用户取消订单: userId={}, orderId={}", user.getId(), id);

        OrderInfo order = orderMapper.findById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }
        if (!order.getUserId().equals(user.getId())) {
            return Result.error("无权操作他人订单");
        }
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            return Result.error("订单状态不支持取消");
        }

        Long userCouponId = order.getUserCouponId();
        if (userCouponId != null && order.getStatus() == 1) {
            userCouponService.returnCoupon(userCouponId);
        }

        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                productMapper.decreaseStock(item.getProductId(), -item.getQuantity());
            }
        }

        orderMapper.updateStatus(id, 4);
        log.info("订单取消成功: orderId={}", id);

        return Result.ok("取消成功");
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
}
