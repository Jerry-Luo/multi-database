-- MySQL DDL
-- 文件: sql/schema-mysql.sql

-- 创建数据库（如果需要）
-- CREATE DATABASE IF NOT EXISTS app DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- USE app;

-- 用户表（使用 t_user 避免保留字冲突）
CREATE TABLE IF NOT EXISTS `t_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name` VARCHAR(100) NOT NULL COMMENT '用户名',
    `email` VARCHAR(200) DEFAULT NULL COMMENT '邮箱',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    `extra` JSON DEFAULT NULL COMMENT '扩展信息（JSON格式）',
    `create_time` DATETIME NOT NULL COMMENT '创建时间',
    `update_time` DATETIME NOT NULL COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 示例数据
INSERT INTO `t_user` (`name`, `email`, `status`, `extra`, `create_time`, `update_time`, `deleted`)
VALUES
    ('张三', 'zhangsan@example.com', 1, '{"level": "vip", "score": 100}', NOW(), NOW(), 0),
    ('李四', 'lisi@example.com', 1, '{"level": "normal", "score": 50}', NOW(), NOW(), 0),
    ('王五', 'wangwu@example.com', 0, '{"level": "normal", "score": 30}', NOW(), NOW(), 0);
