package com.mall.mapper;

import com.mall.entity.Product;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface ProductMapper {
    List<Product> findAll();
    List<Product> findByCategoryId(@Param("categoryId") Long categoryId);
    Product findById(@Param("id") Long id);
    List<Product> search(@Param("keyword") String keyword);
    
    /**
     * 扣减库存并增加销量（原子操作，带库存校验防止超卖）
     * @return 影响行数，0表示库存不足
     */
    int decreaseStock(@Param("id") Long id, @Param("quantity") Integer quantity);

    /** 取消订单时回补库存与销量 */
    int increaseStock(@Param("id") Long id, @Param("quantity") Integer quantity);
}
