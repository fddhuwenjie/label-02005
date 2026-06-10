package com.mall.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private LoginInterceptor loginInterceptor;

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
                        "/api/coupon/receive/**",
                        "/api/user/coupon/**"
                );
    }
}
