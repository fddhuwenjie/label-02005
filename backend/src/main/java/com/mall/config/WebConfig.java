package com.mall.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web配置类
 * 注册拦截器，配置需要登录才能访问的接口路径
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns(
                        "/api/cart/**",       // 购物车相关接口需要登录
                        "/api/order/**",      // 订单相关接口需要登录
                        "/api/comment/add",   // 发表评论需要登录
                        "/api/comment/delete/**", // 删除评论需要登录
                        "/api/user/info",     // 获取用户信息需要登录
                        "/api/user/logout",   // 退出登录需要登录
                        "/api/user/update",   // 修改个人信息需要登录
                        "/api/coupon/claim/**",   // 用户领取优惠券需要登录
                        "/api/coupon/my",         // 我的优惠券需要登录
                        "/api/coupon/usable",     // 订单可用优惠券需要登录
                        "/api/coupon/create",     // 创建优惠券（管理端）
                        "/api/coupon/update",     // 更新优惠券（管理端）
                        "/api/coupon/delete/**",  // 删除优惠券（管理端）
                        "/api/coupon/toggle-status/**", // 启停（管理端）
                        "/api/coupon/distribute"  // 手动发放（管理端）
                );
    }
}
