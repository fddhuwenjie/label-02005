package com.mall.controller;

import com.mall.common.Result;
import com.mall.entity.*;
import com.mall.mapper.CartMapper;
import com.mall.mapper.OrderMapper;
import com.mall.mapper.ProductMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * 订单控制器
 * 提供购物车下单、订单列表查询功能
 */
@Slf4j
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderMapper orderMapper;
    private final CartMapper cartMapper;
    private final ProductMapper productMapper;

    /**
     * 购物车下单：将购物车中所有商品生成一个订单，然后清空购物车
     */
    @PostMapping("/checkout")
    public Result<?> checkout(HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("用户下单请求: userId={}", user.getId());
        List<Cart> cartItems = cartMapper.findByUserId(user.getId());
        if (cartItems == null || cartItems.isEmpty()) {
            log.warn("下单失败: userId={}, 原因=购物车为空", user.getId());
            return Result.error("购物车为空，无法下单");
        }

        // 第一步：校验所有商品库存是否充足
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

        // 第二步：扣减库存（使用乐观锁防止超卖）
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

        OrderInfo order = new OrderInfo();
        order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        order.setUserId(user.getId());
        order.setTotalAmount(totalAmount);
        order.setStatus(0);
        orderMapper.insertOrder(order);
        log.info("订单创建成功: userId={}, orderId={}, orderNo={}, totalAmount={}", 
                user.getId(), order.getId(), order.getOrderNo(), totalAmount);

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

    /**
     * 获取当前用户的订单列表
     */
    @GetMapping("/list")
    public Result<?> list(HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.debug("查询订单列表: userId={}", user.getId());
        return Result.ok(orderMapper.findByUserId(user.getId()));
    }

    /**
     * 获取订单详情
     */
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

    /**
     * 检查当前用户是否购买过某商品
     */
    @GetMapping("/hasPurchased/{productId}")
    public Result<?> hasPurchased(@PathVariable Long productId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        int count = orderMapper.countByUserAndProduct(user.getId(), productId);
        log.debug("检查购买记录: userId={}, productId={}, hasPurchased={}", user.getId(), productId, count > 0);
        return Result.ok(count > 0);
    }
}
