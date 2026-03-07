package com.mall.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户实体类
 */
@Data
public class User {
    private Long id;
    /** 用户名（唯一） */
    private String username;
    /** 密码（BCrypt 加密存储） */
    private String password;
    /** 昵称 */
    private String nickname;
    /** 头像地址 */
    private String avatar;
    /** 创建时间 */
    private LocalDateTime createdAt;
}
