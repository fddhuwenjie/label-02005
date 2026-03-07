package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.CommentDTO;
import com.mall.entity.Comment;
import com.mall.entity.User;
import com.mall.mapper.CommentMapper;
import com.mall.mapper.OrderMapper;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 评论控制器
 * 查看评论无需登录，发表和删除评论需要登录
 */
@Slf4j
@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
public class CommentController {

    private final CommentMapper commentMapper;
    private final OrderMapper orderMapper;

    /**
     * 获取某商品的评论列表（无需登录）
     */
    @GetMapping("/list/{productId}")
    public Result<?> list(@PathVariable Long productId) {
        log.debug("查询商品评论列表: productId={}", productId);
        return Result.ok(commentMapper.findByProductId(productId));
    }

    /**
     * 发表评论（需要登录）
     * 评分范围 1-5，内容不能为空
     */
    @PostMapping("/add")
    public Result<?> add(@Valid @RequestBody CommentDTO dto, HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("发表评论请求: userId={}, productId={}, rating={}", user.getId(), dto.getProductId(), dto.getRating());
        int count = orderMapper.countByUserAndProduct(user.getId(), dto.getProductId());
        if (count == 0) {
            log.warn("发表评论失败: userId={}, productId={}, 原因=未购买过该商品", user.getId(), dto.getProductId());
            return Result.error("只有购买过该商品才能评价");
        }
        int commented = commentMapper.countByUserAndProduct(user.getId(), dto.getProductId());
        if (commented > 0) {
            log.warn("发表评论失败: userId={}, productId={}, 原因=重复评价", user.getId(), dto.getProductId());
            return Result.error("您已评价过该商品，不能重复评价");
        }
        Comment comment = new Comment();
        comment.setUserId(user.getId());
        comment.setProductId(dto.getProductId());
        comment.setContent(dto.getContent());
        comment.setRating(dto.getRating());
        commentMapper.insert(comment);
        log.info("评论发表成功: userId={}, productId={}, commentId={}", user.getId(), dto.getProductId(), comment.getId());
        return Result.ok(null);
    }

    /**
     * 删除评论（需要登录）
     * 校验评论是否属于当前用户，防止越权操作
     */
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("删除评论请求: userId={}, commentId={}", user.getId(), id);
        Comment comment = commentMapper.findById(id);
        if (comment == null) {
            log.warn("删除评论失败: commentId={} 不存在", id);
            return Result.error("评论不存在");
        }
        if (!comment.getUserId().equals(user.getId())) {
            log.warn("越权删除评论: userId={}, commentId={}, ownerId={}", user.getId(), id, comment.getUserId());
            return Result.error("无权删除他人的评论");
        }
        commentMapper.deleteById(id);
        log.info("评论删除成功: userId={}, commentId={}", user.getId(), id);
        return Result.ok(null);
    }
}
