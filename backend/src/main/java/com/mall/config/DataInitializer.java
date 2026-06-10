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
        initSampleCoupons();
    }

    /** 确保订单相关表存在（兼容旧数据库），并补齐新增列 */
    private void ensureOrderTables() {
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS order_info (" +
            "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
            "order_no VARCHAR(64) NOT NULL UNIQUE, " +
            "user_id BIGINT NOT NULL, " +
            "original_amount DECIMAL(10,2) NOT NULL DEFAULT 0, " +
            "discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0, " +
            "total_amount DECIMAL(10,2) NOT NULL, " +
            "user_coupon_id BIGINT DEFAULT NULL, " +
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
        // 兼容旧库：补齐 order_info 新增列
        addColumnIfMissing("order_info", "original_amount", "DECIMAL(10,2) NOT NULL DEFAULT 0");
        addColumnIfMissing("order_info", "discount_amount", "DECIMAL(10,2) NOT NULL DEFAULT 0");
        addColumnIfMissing("order_info", "user_coupon_id", "BIGINT DEFAULT NULL");
    }

    /** 确保优惠券相关表存在 */
    private void ensureCouponTables() {
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS coupon (" +
            "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
            "name VARCHAR(100) NOT NULL, " +
            "type INT NOT NULL, " +
            "value DECIMAL(10,2) NOT NULL, " +
            "min_amount DECIMAL(10,2) NOT NULL DEFAULT 0, " +
            "total_count INT NOT NULL, " +
            "issued_count INT NOT NULL DEFAULT 0, " +
            "receive_limit INT NOT NULL DEFAULT 1, " +
            "distribute_type INT NOT NULL DEFAULT 2, " +
            "start_time DATETIME NOT NULL, " +
            "end_time DATETIME NOT NULL, " +
            "status INT NOT NULL DEFAULT 1, " +
            "version INT NOT NULL DEFAULT 0, " +
            "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS user_coupon (" +
            "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
            "user_id BIGINT NOT NULL, " +
            "coupon_id BIGINT NOT NULL, " +
            "status INT NOT NULL DEFAULT 0, " +
            "order_id BIGINT DEFAULT NULL, " +
            "received_at DATETIME DEFAULT CURRENT_TIMESTAMP, " +
            "used_at DATETIME DEFAULT NULL)"
        );
    }

    /** 添加列（如果不存在） */
    private void addColumnIfMissing(String table, String column, String definition) {
        try {
            Integer cnt = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class, table, column
            );
            if (cnt == null || cnt == 0) {
                jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
                log.info("已为 {} 表新增列 {}", table, column);
            }
        } catch (Exception e) {
            log.warn("检查/新增列失败: {}.{}, msg={}", table, column, e.getMessage());
        }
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

    /** 初始化示例优惠券（仅在表为空时插入） */
    private void initSampleCoupons() {
        try {
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM coupon", Integer.class);
            if (count != null && count > 0) return;
            jdbcTemplate.update(
                "INSERT INTO coupon (name, type, value, min_amount, total_count, receive_limit, " +
                "distribute_type, start_time, end_time, status, version) VALUES " +
                "('新人满100减20券', 1, 20.00, 100.00, 1000, 1, 2, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), 1, 0)," +
                "('全场95折优惠券', 2, 9.5, 0.00, 500, 1, 2, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), 1, 0)," +
                "('满500减50大额券', 1, 50.00, 500.00, 200, 1, 2, NOW(), DATE_ADD(NOW(), INTERVAL 60 DAY), 1, 0)," +
                "('VIP专属8折券', 2, 8.0, 200.00, 100, 1, 1, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), 1, 0)"
            );
            log.info("初始化示例优惠券完成");
        } catch (Exception e) {
            log.warn("初始化示例优惠券失败: {}", e.getMessage());
        }
    }
}
