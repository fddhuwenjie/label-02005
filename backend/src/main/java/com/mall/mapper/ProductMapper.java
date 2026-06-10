package com.mall.mapper;

import com.mall.entity.Product;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface ProductMapper {
    List<Product> findAll();
    List<Product> findByCategoryId(@Param("categoryId") Long categoryId);
    Product findById(@Param("id") Long id);
    List<Product> search(@Param("keyword") String keyword);
    
    int decreaseStock(@Param("id") Long id, @Param("quantity") Integer quantity);
    int increaseSales(@Param("id") Long id, @Param("quantity") Integer quantity);
}
