package com.mall.config;

import com.mall.entity.User;
import com.mall.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 数据初始化器
 * 应用启动时检查并创建必要的表、清理重复数据、插入测试用户
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        ensureOrderTables();
        ensureCouponTables();
        deduplicateData();
        ensureUniqueConstraints();
        initTestUsers();
    }

    /** 确保订单相关表存在（兼容旧数据库） */
    private void ensureOrderTables() {
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS order_info (" +
            "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
            "order_no VARCHAR(64) NOT NULL UNIQUE, " +
            "user_id BIGINT NOT NULL, " +
            "total_amount DECIMAL(10,2) NOT NULL, " +
            "status INT DEFAULT 0, " +
            "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS order_item (" +
            "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
            "order_id BIGINT NOT NULL, " +
            "product_id BIGINT NOT NULL, " +
            "product_name VARCHAR(200), " +
            "product_image VARCHAR(255), " +
            "price DECIMAL(10,2) NOT NULL, " +
            "quantity INT NOT NULL, " +
            "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)"
        );
    }

    /** 确保优惠券相关表存在 */
    private void ensureCouponTables() {
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS coupon (" +
            "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
            "name VARCHAR(100) NOT NULL, " +
            "type TINYINT NOT NULL COMMENT '1-满减券 2-折扣券', " +
            "value DECIMAL(10,2) NOT NULL, " +
            "min_amount DECIMAL(10,2) NOT NULL DEFAULT 0, " +
            "total_count INT NOT NULL, " +
            "issued_count INT NOT NULL DEFAULT 0, " +
            "receive_limit INT NOT NULL DEFAULT 1, " +
            "distribute_type TINYINT NOT NULL DEFAULT 1 COMMENT '1-手动发放 2-全站自动领取', " +
            "start_time DATETIME NOT NULL, " +
            "end_time DATETIME NOT NULL, " +
            "status TINYINT NOT NULL DEFAULT 1 COMMENT '0-禁用 1-启用', " +
            "created_at DATETIME DEFAULT CURRENT_TIMESTAMP, " +
            "updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS user_coupon (" +
            "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
            "user_id BIGINT NOT NULL, " +
            "coupon_id BIGINT NOT NULL, " +
            "status TINYINT NOT NULL DEFAULT 0 COMMENT '0-未使用 1-已使用 2-已过期', " +
            "order_id BIGINT, " +
            "used_at DATETIME, " +
            "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)"
        );
        try {
            jdbcTemplate.execute(
                "ALTER TABLE order_info ADD COLUMN discount_amount DECIMAL(10,2) DEFAULT 0"
            );
        } catch (Exception e) { /* 列已存在 */ }
        try {
            jdbcTemplate.execute(
                "ALTER TABLE order_info ADD COLUMN pay_amount DECIMAL(10,2)"
            );
        } catch (Exception e) { /* 列已存在 */ }
        try {
            jdbcTemplate.execute(
                "ALTER TABLE order_info ADD COLUMN coupon_id BIGINT"
            );
        } catch (Exception e) { /* 列已存在 */ }
        try {
            jdbcTemplate.execute(
                "UPDATE order_info SET discount_amount = 0, pay_amount = total_amount WHERE pay_amount IS NULL"
            );
        } catch (Exception e) { /* 忽略 */ }
        log.info("优惠券表检查完成");
    }

    /** 清理分类和商品表中的重复数据，只保留每个 name 最小 id 的记录 */
    private void deduplicateData() {
        // 清理重复分类
        jdbcTemplate.execute(
            "DELETE c1 FROM category c1 " +
            "INNER JOIN category c2 ON c1.name = c2.name AND c1.id > c2.id"
        );
        // 清理重复商品
        jdbcTemplate.execute(
            "DELETE p1 FROM product p1 " +
            "INNER JOIN product p2 ON p1.name = p2.name AND p1.id > p2.id"
        );
        log.info("重复数据清理完成");
    }

    /** 确保 category.name 和 product.name 有唯一约束 */
    private void ensureUniqueConstraints() {
        try {
            jdbcTemplate.execute(
                "ALTER TABLE category ADD UNIQUE INDEX uk_category_name (name)"
            );
        } catch (Exception e) {
            // 索引已存在，忽略
        }
        try {
            jdbcTemplate.execute(
                "ALTER TABLE product ADD UNIQUE INDEX uk_product_name (name)"
            );
        } catch (Exception e) {
            // 索引已存在，忽略
        }
    }

    /** 初始化测试用户 */
    private void initTestUsers() {
        if (userMapper.findByUsername("admin") == null) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("123456"));
            admin.setNickname("管理员");
            userMapper.insert(admin);
        }
        if (userMapper.findByUsername("test") == null) {
            User test = new User();
            test.setUsername("test");
            test.setPassword(passwordEncoder.encode("123456"));
            test.setNickname("测试用户");
            userMapper.insert(test);
        }
    }
}
