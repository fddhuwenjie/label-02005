package com.mall.mapper;

import com.mall.entity.Comment;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CommentMapper {
    Comment findById(@Param("id") Long id);
    List<Comment> findByProductId(@Param("productId") Long productId);
    int countByUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);
    /** 获取用户已评价的商品ID列表 */
    List<Long> findCommentedProductIds(@Param("userId") Long userId);
    void insert(Comment comment);
    void deleteById(@Param("id") Long id);
}
