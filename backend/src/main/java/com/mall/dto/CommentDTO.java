package com.mall.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * 评论请求参数
 */
@Data
public class CommentDTO {
    @NotNull(message = "商品ID不能为空")
    private Long productId;

    @NotBlank(message = "评论内容不能为空")
    @Size(min = 1, max = 500, message = "评论内容长度为1-500个字符")
    private String content;

    @Min(value = 1, message = "评分最低为1")
    @Max(value = 5, message = "评分最高为5")
    private Integer rating = 5;
}
