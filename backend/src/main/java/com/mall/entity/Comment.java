package com.mall.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 评论实体类
 */
@Data
public class Comment {
    private Long id;
    /** 评论用户ID */
    private Long userId;
    /** 商品ID */
    private Long productId;
    /** 评论内容 */
    private String content;
    /** 评分（1-5） */
    private Integer rating;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 用户昵称（查询时关联填充） */
    private String nickname;
    /** 用户头像（查询时关联填充） */
    private String avatar;
}
