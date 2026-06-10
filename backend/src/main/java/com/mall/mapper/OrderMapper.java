package com.mall.mapper;

import com.mall.entity.OrderInfo;
import com.mall.entity.OrderItem;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface OrderMapper {
    void insertOrder(OrderInfo order);
    void insertOrderItem(OrderItem item);
    List<OrderInfo> findByUserId(@Param("userId") Long userId);
    OrderInfo findById(@Param("id") Long id);
    List<OrderItem> findItemsByOrderId(@Param("orderId") Long orderId);
    int countByUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);
    Long findUserCouponIdByOrderId(@Param("orderId") Long orderId);
}
