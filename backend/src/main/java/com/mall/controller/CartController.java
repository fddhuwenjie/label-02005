package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.CartDTO;
import com.mall.entity.Cart;
import com.mall.entity.Product;
import com.mall.entity.User;
import com.mall.mapper.CartMapper;
import com.mall.mapper.ProductMapper;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 购物车控制器
 * 所有接口均需要登录（由拦截器控制）
 */
@Slf4j
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartMapper cartMapper;
    private final ProductMapper productMapper;

    /**
     * 获取当前用户的购物车列表（含商品信息）
     */
    @GetMapping("/list")
    public Result<?> list(HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.debug("查询购物车列表: userId={}", user.getId());
        return Result.ok(cartMapper.findByUserId(user.getId()));
    }

    /**
     * 添加商品到购物车
     * 如果商品已在购物车中，则累加数量
     */
    @PostMapping("/add")
    public Result<?> add(@Valid @RequestBody CartDTO dto, HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("添加商品到购物车: userId={}, productId={}, quantity={}", user.getId(), dto.getProductId(), dto.getQuantity());
        
        Product product = productMapper.findById(dto.getProductId());
        if (product == null) {
            log.warn("添加购物车失败: productId={} 不存在", dto.getProductId());
            return Result.error("商品不存在");
        }
        
        Cart existing = cartMapper.findByUserAndProduct(user.getId(), dto.getProductId());
        int totalQuantity = dto.getQuantity() + (existing != null ? existing.getQuantity() : 0);
        
        if (product.getStock() < totalQuantity) {
            log.warn("添加购物车失败: productId={}, 库存不足, stock={}, requested={}", 
                    dto.getProductId(), product.getStock(), totalQuantity);
            return Result.error("库存不足，无法添加。当前库存仅剩 " + product.getStock() + " 件");
        }
        
        if (existing != null) {
            cartMapper.updateQuantity(existing.getId(), totalQuantity);
            log.info("购物车商品数量累加: cartId={}, newQuantity={}", existing.getId(), totalQuantity);
        } else {
            Cart cart = new Cart();
            cart.setUserId(user.getId());
            cart.setProductId(dto.getProductId());
            cart.setQuantity(dto.getQuantity());
            cartMapper.insert(cart);
            log.info("购物车新增商品: userId={}, productId={}", user.getId(), dto.getProductId());
        }
        return Result.ok(null);
    }

    /**
     * 更新购物车商品数量
     * 校验购物车记录是否属于当前用户，防止越权操作
     */
    @PutMapping("/update/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody CartDTO dto, HttpSession session) {
        if (dto.getQuantity() < 1) {
            log.warn("更新购物车失败: cartId={}, 数量不能小于1", id);
            return Result.error("数量不能小于1");
        }
        User user = (User) session.getAttribute("user");
        Cart cart = cartMapper.findById(id);
        if (cart == null) {
            log.warn("更新购物车失败: cartId={} 不存在", id);
            return Result.error("购物车记录不存在");
        }
        if (!cart.getUserId().equals(user.getId())) {
            log.warn("越权操作购物车: userId={}, cartId={}, ownerId={}", user.getId(), id, cart.getUserId());
            return Result.error("无权操作他人的购物车");
        }
        
        Product product = productMapper.findById(cart.getProductId());
        if (product == null) {
            log.warn("更新购物车失败: productId={} 不存在", cart.getProductId());
            return Result.error("商品不存在");
        }
        if (product.getStock() < dto.getQuantity()) {
            log.warn("更新购物车失败: productId={}, 库存不足, stock={}, requested={}", 
                    cart.getProductId(), product.getStock(), dto.getQuantity());
            return Result.error("库存不足，无法修改数量。当前库存仅剩 " + product.getStock() + " 件");
        }
        
        cartMapper.updateQuantity(id, dto.getQuantity());
        log.info("购物车数量更新: cartId={}, quantity={}", id, dto.getQuantity());
        return Result.ok(null);
    }

    /**
     * 删除购物车中的某个商品
     * 校验购物车记录是否属于当前用户，防止越权操作
     */
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        Cart cart = cartMapper.findById(id);
        if (cart == null) {
            log.warn("删除购物车失败: cartId={} 不存在", id);
            return Result.error("购物车记录不存在");
        }
        if (!cart.getUserId().equals(user.getId())) {
            log.warn("越权删除购物车: userId={}, cartId={}, ownerId={}", user.getId(), id, cart.getUserId());
            return Result.error("无权操作他人的购物车");
        }
        cartMapper.deleteById(id);
        log.info("购物车商品删除: userId={}, cartId={}", user.getId(), id);
        return Result.ok(null);
    }

    /**
     * 清空当前用户的购物车
     */
    @DeleteMapping("/clear")
    public Result<?> clear(HttpSession session) {
        User user = (User) session.getAttribute("user");
        cartMapper.deleteByUserId(user.getId());
        log.info("购物车清空: userId={}", user.getId());
        return Result.ok(null);
    }
}
