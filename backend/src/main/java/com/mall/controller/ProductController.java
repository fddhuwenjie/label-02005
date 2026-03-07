package com.mall.controller;

import com.mall.common.Result;
import com.mall.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 商品控制器
 * 提供商品列表、详情、搜索等功能（无需登录）
 */
@Slf4j
@RestController
@RequestMapping("/api/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductMapper productMapper;

    /**
     * 获取商品列表
     * 可选按分类ID筛选，默认按销量降序
     */
    @GetMapping("/list")
    public Result<?> list(@RequestParam(required = false) Long categoryId) {
        log.debug("查询商品列表: categoryId={}", categoryId);
        if (categoryId != null) {
            return Result.ok(productMapper.findByCategoryId(categoryId));
        }
        return Result.ok(productMapper.findAll());
    }

    /**
     * 获取商品详情
     */
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        log.debug("查询商品详情: productId={}", id);
        var product = productMapper.findById(id);
        if (product == null) {
            log.warn("商品不存在: productId={}", id);
            return Result.error("商品不存在");
        }
        return Result.ok(product);
    }

    /**
     * 搜索商品（按名称模糊匹配）
     */
    @GetMapping("/search")
    public Result<?> search(@RequestParam String keyword) {
        log.info("商品搜索: keyword={}", keyword);
        if (keyword == null || keyword.trim().isEmpty()) {
            log.warn("商品搜索失败: 关键词为空");
            return Result.error("搜索关键词不能为空");
        }
        return Result.ok(productMapper.search(keyword.trim()));
    }
}
