package com.mall.controller;

import com.mall.common.Result;
import com.mall.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 分类控制器
 * 提供商品分类列表查询（无需登录）
 */
@Slf4j
@RestController
@RequestMapping("/api/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryMapper categoryMapper;

    /**
     * 获取所有分类列表，按排序字段升序
     */
    @GetMapping("/list")
    public Result<?> list() {
        log.debug("查询分类列表");
        return Result.ok(categoryMapper.findAll());
    }
}
