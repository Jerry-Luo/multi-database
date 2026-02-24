-- KingbaseES V9 / PostgreSQL DDL
-- 文件: sql/schema-kingbase.sql

-- 创建数据库（如果需要，需要在 ksql/psql 命令行执行）
-- CREATE DATABASE app;
-- \c app

-- 用户表（使用 t_user 避免保留字冲突）
CREATE TABLE IF NOT EXISTS t_user (
    id BIGSERIAL PRIMARY KEY,                           -- 自增主键
    name VARCHAR(100) NOT NULL,                         -- 用户名
    email VARCHAR(200) DEFAULT NULL,                    -- 邮箱
    status SMALLINT NOT NULL DEFAULT 1,                 -- 状态：0-禁用，1-启用
    extra JSONB DEFAULT NULL,                           -- 扩展信息（JSONB格式，性能更好）
    create_time TIMESTAMP NOT NULL,                     -- 创建时间
    update_time TIMESTAMP NOT NULL,                     -- 更新时间
    deleted SMALLINT NOT NULL DEFAULT 0                 -- 逻辑删除：0-未删除，1-已删除
);

-- 索引
CREATE INDEX IF NOT EXISTS idx_t_user_status ON t_user (status);
CREATE INDEX IF NOT EXISTS idx_t_user_create_time ON t_user (create_time);

-- 表注释（KingbaseES/PostgreSQL 使用 COMMENT ON 语法）
COMMENT ON TABLE t_user IS '用户表';
COMMENT ON COLUMN t_user.id IS '主键';
COMMENT ON COLUMN t_user.name IS '用户名';
COMMENT ON COLUMN t_user.email IS '邮箱';
COMMENT ON COLUMN t_user.status IS '状态：0-禁用，1-启用';
COMMENT ON COLUMN t_user.extra IS '扩展信息（JSON格式）';
COMMENT ON COLUMN t_user.create_time IS '创建时间';
COMMENT ON COLUMN t_user.update_time IS '更新时间';
COMMENT ON COLUMN t_user.deleted IS '逻辑删除：0-未删除，1-已删除';

-- 示例数据
INSERT INTO t_user (name, email, status, extra, create_time, update_time, deleted)
VALUES
    ('张三', 'zhangsan@example.com', 1, '{"level": "vip", "score": 100}'::jsonb, NOW(), NOW(), 0),
    ('李四', 'lisi@example.com', 1, '{"level": "normal", "score": 50}'::jsonb, NOW(), NOW(), 0),
    ('王五', 'wangwu@example.com', 0, '{"level": "normal", "score": 30}'::jsonb, NOW(), NOW(), 0);
