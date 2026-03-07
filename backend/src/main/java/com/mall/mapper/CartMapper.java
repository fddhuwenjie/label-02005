package com.mall.mapper;

import com.mall.entity.Cart;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CartMapper {
    Cart findById(@Param("id") Long id);
    List<Cart> findByUserId(@Param("userId") Long userId);
    Cart findByUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);
    void insert(Cart cart);
    void updateQuantity(@Param("id") Long id, @Param("quantity") Integer quantity);
    void deleteById(@Param("id") Long id);
    void deleteByUserId(@Param("userId") Long userId);
}
