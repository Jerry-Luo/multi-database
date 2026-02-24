-- H2 数据库 Schema（用于测试）
-- 文件: src/test/resources/schema-h2.sql

CREATE TABLE IF NOT EXISTS t_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(200) DEFAULT NULL,
    status INT NOT NULL DEFAULT 1,
    extra VARCHAR(2000) DEFAULT NULL,
    create_time TIMESTAMP NOT NULL,
    update_time TIMESTAMP NOT NULL,
    deleted INT NOT NULL DEFAULT 0
);

-- 测试数据
INSERT INTO t_user (name, email, status, extra, create_time, update_time, deleted)
VALUES
    ('测试用户1', 'test1@example.com', 1, '{"level": "vip", "score": 100}', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
    ('测试用户2', 'test2@example.com', 1, '{"level": "normal", "score": 50}', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
    ('测试用户3', 'test3@example.com', 0, '{"level": "normal", "score": 30}', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
