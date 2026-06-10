package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.LoginDTO;
import com.mall.dto.RegisterDTO;
import com.mall.entity.User;
import com.mall.mapper.UserMapper;
import com.mall.service.CouponService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

/**
 * 用户控制器
 * 处理登录、注册、用户信息获取、退出登录等操作
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final CouponService couponService;

    /**
     * 用户登录
     * 校验用户名密码，成功后将用户信息存入 Session
     */
    @PostMapping("/login")
    public Result<?> login(@Valid @RequestBody LoginDTO dto, HttpSession session) {
        log.info("用户登录请求: username={}", dto.getUsername());
        User user = userMapper.findByUsername(dto.getUsername());
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            log.warn("用户登录失败: username={}, 原因=用户名或密码错误", dto.getUsername());
            return Result.error("用户名或密码错误");
        }
        session.setAttribute("user", user);
        log.info("用户登录成功: userId={}, username={}", user.getId(), user.getUsername());
        couponService.autoReceiveForUser(user.getId());
        user.setPassword(null);
        return Result.ok(user);
    }

    /**
     * 用户注册
     * 密码使用 BCrypt 加密存储
     */
    @PostMapping("/register")
    public Result<?> register(@Valid @RequestBody RegisterDTO dto) {
        log.info("用户注册请求: username={}", dto.getUsername());
        if (userMapper.findByUsername(dto.getUsername()) != null) {
            log.warn("用户注册失败: username={}, 原因=用户名已存在", dto.getUsername());
            return Result.error("用户名已存在");
        }
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername());
        userMapper.insert(user);
        log.info("用户注册成功: userId={}, username={}", user.getId(), user.getUsername());
        user.setPassword(null);
        return Result.ok(user);
    }

    /**
     * 获取当前登录用户信息（需要登录）
     */
    @GetMapping("/info")
    public Result<?> info(HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.debug("获取用户信息: userId={}", user.getId());
        user.setPassword(null);
        return Result.ok(user);
    }

    /**
     * 退出登录，销毁 Session
     */
    @PostMapping("/logout")
    public Result<?> logout(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            log.info("用户退出登录: userId={}, username={}", user.getId(), user.getUsername());
        }
        session.invalidate();
        return Result.ok(null);
    }

    /**
     * 修改个人信息（昵称、头像）
     */
    @PutMapping("/update")
    public Result<?> update(@RequestBody java.util.Map<String, String> params, HttpSession session) {
        User user = (User) session.getAttribute("user");
        log.info("用户更新个人信息: userId={}", user.getId());
        String nickname = params.get("nickname");
        String avatar = params.get("avatar");
        if (nickname != null && !nickname.trim().isEmpty()) {
            user.setNickname(nickname.trim());
        }
        if (avatar != null && !avatar.trim().isEmpty()) {
            user.setAvatar(avatar.trim());
        }
        userMapper.update(user);
        session.setAttribute("user", user);
        log.info("用户信息更新成功: userId={}", user.getId());
        user.setPassword(null);
        return Result.ok(user);
    }
}
