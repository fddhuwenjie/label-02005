package com.mall.mapper;

import com.mall.entity.User;
import org.apache.ibatis.annotations.Param;

public interface UserMapper {
    User findByUsername(@Param("username") String username);
    void insert(User user);
    void update(User user);
}
