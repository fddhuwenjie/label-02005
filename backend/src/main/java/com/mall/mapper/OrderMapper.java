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
    /** 检查用户是否购买过某商品 */
    int countByUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);

    /** 更新订单状态（带预期状态校验） */
    int updateStatus(@Param("id") Long id,
                     @Param("expectedStatus") Integer expectedStatus,
                     @Param("newStatus") Integer newStatus);

    /** 更新订单金额与所用优惠券（同事务内） */
    int updateAmount(@Param("id") Long id,
                     @Param("discountAmount") java.math.BigDecimal discountAmount,
                     @Param("totalAmount") java.math.BigDecimal totalAmount,
                     @Param("userCouponId") Long userCouponId);
}
