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
                        "/api/cart/**",
                        "/api/order/**",
                        "/api/comment/add",
                        "/api/comment/delete/**",
                        "/api/user/info",
                        "/api/user/logout",
                        "/api/user/update",
                        "/api/coupon/my",
                        "/api/coupon/usable",
                        "/api/coupon/receive/**",
                        "/api/coupon/received/**",
                        "/api/coupon/calculate",
                        "/api/admin/**"
                );
    }
}
