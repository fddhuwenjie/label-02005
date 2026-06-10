-- 设置字符集
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- 创建数据库
CREATE DATABASE IF NOT EXISTS taobao_mall DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE taobao_mall;

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    avatar VARCHAR(255) DEFAULT '/default-avatar.png',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 分类表
CREATE TABLE IF NOT EXISTS category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL UNIQUE,
    icon VARCHAR(255),
    sort_order INT DEFAULT 0
);

-- 商品表
CREATE TABLE IF NOT EXISTS product (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL UNIQUE,
    description TEXT,
    price DECIMAL(10,2) NOT NULL,
    original_price DECIMAL(10,2),
    image VARCHAR(255),
    images VARCHAR(1000),
    category_id BIGINT,
    stock INT DEFAULT 0,
    sales INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 购物车表
CREATE TABLE IF NOT EXISTS cart (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT DEFAULT 1,
    checked TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 订单表
CREATE TABLE IF NOT EXISTS `order_info` (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL COMMENT '商品总金额',
    discount_amount DECIMAL(10,2) DEFAULT 0 COMMENT '优惠金额',
    pay_amount DECIMAL(10,2) NOT NULL COMMENT '实付金额',
    user_coupon_id BIGINT COMMENT '使用的用户优惠券ID',
    status INT DEFAULT 0 COMMENT '0-待付款 1-已付款 2-已发货 3-已完成 4-已取消',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 订单明细表
CREATE TABLE IF NOT EXISTS order_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(200),
    product_image VARCHAR(255),
    price DECIMAL(10,2) NOT NULL,
    quantity INT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 评论表
CREATE TABLE IF NOT EXISTS comment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    rating INT DEFAULT 5,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 优惠券模板表
CREATE TABLE IF NOT EXISTS coupon (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL COMMENT '优惠券名称',
    type TINYINT NOT NULL COMMENT '类型：1-满减券 2-折扣券',
    value DECIMAL(10,2) NOT NULL COMMENT '面额（满减券）或折扣率（折扣券，如0.8表示8折）',
    min_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '使用门槛（最低消费金额）',
    total_count INT NOT NULL COMMENT '发放总量',
    received_count INT NOT NULL DEFAULT 0 COMMENT '已领取数量',
    used_count INT NOT NULL DEFAULT 0 COMMENT '已使用数量',
    start_time DATETIME NOT NULL COMMENT '有效期开始时间',
    end_time DATETIME NOT NULL COMMENT '有效期结束时间',
    receive_type TINYINT NOT NULL DEFAULT 1 COMMENT '领取方式：1-手动发放 2-全站自动领取',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用 1-启用',
    version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 用户优惠券表
CREATE TABLE IF NOT EXISTS user_coupon (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    coupon_id BIGINT NOT NULL COMMENT '优惠券模板ID',
    coupon_name VARCHAR(100) NOT NULL COMMENT '优惠券名称（冗余）',
    type TINYINT NOT NULL COMMENT '类型：1-满减券 2-折扣券',
    value DECIMAL(10,2) NOT NULL COMMENT '面额或折扣率',
    min_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '使用门槛',
    status TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-未使用 1-已使用 2-已过期',
    order_id BIGINT COMMENT '使用的订单ID',
    receive_time DATETIME NOT NULL COMMENT '领取时间',
    use_time DATETIME COMMENT '使用时间',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_coupon_id (coupon_id),
    INDEX idx_user_coupon (user_id, coupon_id)
);

-- 插入测试用户（密码为 123456 的 BCrypt 加密值）
INSERT IGNORE INTO user (username, password, nickname) VALUES ('admin', '$2a$10$XdH0Ce9J/HiHEmvnLY4yX.kP4UwPYcRVrvv3AZcZtmSXwkufb16hG', '管理员');
INSERT IGNORE INTO user (username, password, nickname) VALUES ('test', '$2a$10$XdH0Ce9J/HiHEmvnLY4yX.kP4UwPYcRVrvv3AZcZtmSXwkufb16hG', '测试用户');

INSERT IGNORE INTO category (name, icon, sort_order) VALUES
('手机数码', '📱', 1), ('电脑办公', '💻', 2), ('家用电器', '🏠', 3),
('服饰鞋包', '👗', 4), ('美妆护肤', '💄', 5), ('食品生鲜', '🍎', 6),
('图书文具', '📚', 7), ('运动户外', '⚽', 8);

INSERT IGNORE INTO product (name, description, price, original_price, image, category_id, stock, sales) VALUES
('iPhone 15 Pro Max 256GB', '苹果最新旗舰手机，A17 Pro芯片，钛金属设计', 9999.00, 10999.00, 'https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=400&h=400&fit=crop', 1, 7, 2580),
('MacBook Pro 14英寸 M3', '强劲性能，超长续航，Liquid Retina XDR显示屏', 14999.00, 16999.00, 'https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=400&h=400&fit=crop', 2, 8, 1230),
('华为Mate 60 Pro', '麒麟芯片回归，卫星通话，超强影像系统', 6999.00, 7999.00, 'https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=400&h=400&fit=crop', 1, 10, 5680),
('索尼WH-1000XM5头戴式耳机', '行业领先降噪，30小时续航，高解析度音频', 2499.00, 2999.00, 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=400&h=400&fit=crop', 1, 5, 890),
('Nike Air Max 270', '经典气垫跑鞋，舒适透气，时尚百搭', 899.00, 1299.00, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=400&h=400&fit=crop', 4, 4, 4520),
('兰蔻小黑瓶精华液', '肌底修护精华，改善肌肤状态，焕发光彩', 760.00, 950.00, 'https://images.unsplash.com/photo-1571781926291-c477ebfd024b?w=400&h=400&fit=crop', 5, 2, 8900),
('三只松鼠坚果大礼包', '精选多种坚果，新鲜美味，送礼佳品', 128.00, 199.00, 'https://images.unsplash.com/photo-1536816579748-4ecb3f03d72a?w=400&h=400&fit=crop', 6, 1, 15600);

INSERT IGNORE INTO comment (user_id, product_id, content, rating) VALUES
(2, 1, '手机非常好用，拍照效果很棒！', 5),
(2, 1, '物流很快，包装完好，满意！', 5),
(2, 3, '华为yyds，信号特别好', 5),
(2, 6, '鞋子很舒服，穿着跑步很轻便', 4);
