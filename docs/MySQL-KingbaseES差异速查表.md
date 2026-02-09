# MySQL vs KingbaseES 差异速查表

> 快速查阅手册，用于日常开发参考

---

## 1. 语法差异对照表

| 功能 | MySQL | KingbaseES (V9) | 处理方式 |
|------|-------|-----------------|----------|
| **分页** | `LIMIT offset, size` | `LIMIT size OFFSET offset` | MP 自动处理 |
| **Upsert** | `ON DUPLICATE KEY UPDATE` | `ON CONFLICT ... DO UPDATE` | databaseId |
| **自增主键** | `AUTO_INCREMENT` | `SERIAL` / `BIGSERIAL` | DDL 区分 |
| **字符串拼接** | `CONCAT(a, b)` 或 `||` | `||` 或 `CONCAT(a, b)` | 统一用 CONCAT |
| **条件表达式** | `IF(cond, a, b)` | `CASE WHEN cond THEN a ELSE b END` | 统一用 CASE |
| **当前时间** | `NOW()` | `NOW()` | ✅ 通用 |
| **当前日期** | `CURDATE()` | `CURRENT_DATE` | 统一用 CURRENT_DATE |
| **日期格式化** | `DATE_FORMAT(date, '%Y-%m-%d')` | `TO_CHAR(date, 'YYYY-MM-DD')` | databaseId |
| **字符串截取** | `SUBSTRING(str, start, len)` | `SUBSTRING(str FROM start FOR len)` | 统一用前者 |
| **空值处理** | `IFNULL(a, b)` | `COALESCE(a, b)` | 统一用 COALESCE |
| **类型转换** | `CAST(x AS SIGNED)` | `CAST(x AS INTEGER)` | databaseId |
| **布尔值** | `TINYINT(1)`: 0/1 | `BOOLEAN`: true/false | Java 层处理 |
| **表名引用** | \`table\` | "table" | DDL/XML 区分 |
| **正则匹配** | `REGEXP` | `~` 或 `SIMILAR TO` | databaseId |

---

## 2. 函数差异对照表

### 2.1 字符串函数

| 功能 | MySQL | KingbaseES | 建议 |
|------|-------|------------|------|
| 长度 | `LENGTH()` / `CHAR_LENGTH()` | `LENGTH()` / `CHAR_LENGTH()` | ✅ 通用 |
| 转大写 | `UPPER()` | `UPPER()` | ✅ 通用 |
| 转小写 | `LOWER()` | `LOWER()` | ✅ 通用 |
| 去空格 | `TRIM()` | `TRIM()` | ✅ 通用 |
| 替换 | `REPLACE()` | `REPLACE()` | ✅ 通用 |
| 查找位置 | `LOCATE(sub, str)` | `POSITION(sub IN str)` | databaseId |
| 左填充 | `LPAD(str, len, pad)` | `LPAD(str, len, pad)` | ✅ 通用 |

### 2.2 日期函数

| 功能 | MySQL | KingbaseES | 建议 |
|------|-------|------------|------|
| 当前时间戳 | `NOW()` | `NOW()` | ✅ 通用 |
| 当前日期 | `CURDATE()` | `CURRENT_DATE` | 统一用后者 |
| 日期加减 | `DATE_ADD(date, INTERVAL 1 DAY)` | `date + INTERVAL '1 day'` | databaseId |
| 提取年份 | `YEAR(date)` | `EXTRACT(YEAR FROM date)` | 统一用 EXTRACT |
| 日期差 | `DATEDIFF(d1, d2)` | `d1 - d2` 或 `AGE(d1, d2)` | databaseId |
| 格式化 | `DATE_FORMAT(date, '%Y-%m-%d')` | `TO_CHAR(date, 'YYYY-MM-DD')` | databaseId |

### 2.3 数学函数

| 功能 | MySQL | KingbaseES | 建议 |
|------|-------|------------|------|
| 绝对值 | `ABS()` | `ABS()` | ✅ 通用 |
| 四舍五入 | `ROUND()` | `ROUND()` | ✅ 通用 |
| 向上取整 | `CEIL()` / `CEILING()` | `CEIL()` / `CEILING()` | ✅ 通用 |
| 向下取整 | `FLOOR()` | `FLOOR()` | ✅ 通用 |
| 取模 | `MOD()` 或 `%` | `MOD()` 或 `%` | ✅ 通用 |
| 随机数 | `RAND()` | `RANDOM()` | databaseId |

### 2.4 JSON 函数

| 功能 | MySQL | KingbaseES | 建议 |
|------|-------|------------|------|
| 提取值 | `JSON_EXTRACT(col, '$.key')` | `col::jsonb -> 'key'` | databaseId |
| 提取文本 | `JSON_UNQUOTE(JSON_EXTRACT(...))` | `col::jsonb ->> 'key'` | databaseId |
| 数组长度 | `JSON_LENGTH(col)` | `jsonb_array_length(col::jsonb)` | databaseId |
| 包含判断 | `JSON_CONTAINS()` | `@>` 操作符 | databaseId |
| 设置值 | `JSON_SET()` | `jsonb_set()` | databaseId |

### 2.5 聚合函数

| 功能 | MySQL | KingbaseES | 建议 |
|------|-------|------------|------|
| 计数 | `COUNT()` | `COUNT()` | ✅ 通用 |
| 求和 | `SUM()` | `SUM()` | ✅ 通用 |
| 平均值 | `AVG()` | `AVG()` | ✅ 通用 |
| 最大值 | `MAX()` | `MAX()` | ✅ 通用 |
| 最小值 | `MIN()` | `MIN()` | ✅ 通用 |
| 字符串聚合 | `GROUP_CONCAT()` | `STRING_AGG()` | databaseId |

---

## 3. DDL 差异对照表

### 3.1 数据类型

| 类型 | MySQL | KingbaseES | 说明 |
|------|-------|------------|------|
| 自增整数 | `INT AUTO_INCREMENT` | `SERIAL` | 4字节 |
| 自增长整数 | `BIGINT AUTO_INCREMENT` | `BIGSERIAL` | 8字节 |
| 短整数 | `TINYINT` | `SMALLINT` | KingbaseES 无 TINYINT |
| 布尔 | `TINYINT(1)` | `BOOLEAN` | 建议统一用 SMALLINT |
| 变长字符串 | `VARCHAR(n)` | `VARCHAR(n)` | ✅ 通用 |
| 长文本 | `TEXT` / `LONGTEXT` | `TEXT` | KingbaseES 无长度限制 |
| 二进制 | `BLOB` / `LONGBLOB` | `BYTEA` | 类型不同 |
| 日期 | `DATE` | `DATE` | ✅ 通用 |
| 时间 | `TIME` | `TIME` | ✅ 通用 |
| 日期时间 | `DATETIME` | `TIMESTAMP` | 建议统一用 TIMESTAMP |
| JSON | `JSON` | `JSONB` | JSONB 性能更好 |

### 3.2 表定义

```sql
-- MySQL
CREATE TABLE `user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(100) NOT NULL,
    `status` TINYINT DEFAULT 1,
    `extra` JSON,
    `create_time` DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- KingbaseES
CREATE TABLE "user" (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    status SMALLINT DEFAULT 1,
    extra JSONB,
    create_time TIMESTAMP NOT NULL
);
```

### 3.3 索引

```sql
-- MySQL
CREATE INDEX idx_status ON `user` (`status`);
ALTER TABLE `user` ADD INDEX idx_name (`name`);

-- KingbaseES
CREATE INDEX idx_status ON "user" (status);
CREATE INDEX idx_name ON "user" (name);
```

### 3.4 注释

```sql
-- MySQL
CREATE TABLE user (
    id BIGINT COMMENT '主键'
) COMMENT '用户表';

-- KingbaseES
COMMENT ON TABLE "user" IS '用户表';
COMMENT ON COLUMN "user".id IS '主键';
```

---

## 4. 常用 SQL 模式速查

### 4.1 分页查询

```sql
-- MySQL (MyBatis-Plus 自动生成)
SELECT * FROM user LIMIT 10, 20

-- KingbaseES (MyBatis-Plus 自动生成)
SELECT * FROM "user" LIMIT 20 OFFSET 10
```

### 4.2 Upsert

```sql
-- MySQL
INSERT INTO user (id, name) VALUES (1, 'test')
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- KingbaseES
INSERT INTO "user" (id, name) VALUES (1, 'test')
ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name;
```

### 4.3 批量插入

```sql
-- MySQL & KingbaseES (通用)
INSERT INTO user (name, status) VALUES
    ('user1', 1),
    ('user2', 1),
    ('user3', 0);
```

### 4.4 存在则查询

```sql
-- MySQL & KingbaseES (通用)
SELECT * FROM user WHERE EXISTS (
    SELECT 1 FROM orders WHERE orders.user_id = user.id
);
```

### 4.5 CASE WHEN

```sql
-- MySQL & KingbaseES (通用)
SELECT
    name,
    CASE
        WHEN status = 1 THEN '启用'
        WHEN status = 0 THEN '禁用'
        ELSE '未知'
    END AS status_text
FROM user;
```

---

## 5. 快速检查清单

在编写 SQL 时，检查以下项目：

| 检查项 | 是否需要 databaseId |
|--------|---------------------|
| 使用了 `LIMIT offset, size` | ✅ 使用分页插件自动处理 |
| 使用了 `ON DUPLICATE KEY` | ❌ 需要 databaseId |
| 使用了 `IF()` 函数 | ❌ 改用 `CASE WHEN` |
| 使用了 `IFNULL()` | ❌ 改用 `COALESCE()` |
| 使用了 `JSON_EXTRACT()` | ❌ 需要 databaseId |
| 使用了 `DATE_FORMAT()` | ❌ 需要 databaseId |
| 使用了 `GROUP_CONCAT()` | ❌ 需要 databaseId |
| 表名是保留字（如 user） | ❌ 需要引号处理 |
