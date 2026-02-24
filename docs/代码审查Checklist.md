# 多数据库兼容 Code Review Checklist

> 用于代码审查时检查多数据库兼容性

---

## 1. Wrapper 使用检查

### 1.1 禁止使用的方法

| 检查项 | 状态 |
|--------|------|
| ❌ 是否使用了 `apply()` 包含数据库特定函数？ | [ ] |
| ❌ 是否使用了 `last("LIMIT n")` 硬编码分页？ | [ ] |
| ❌ 是否使用了 `apply("IF(...)")` 条件函数？ | [ ] |
| ❌ 是否使用了 `apply("JSON_EXTRACT(...)")` JSON 函数？ | [ ] |

### 1.2 正确使用方式

| 检查项 | 状态 |
|--------|------|
| ✅ 分页是否使用 `Page<T>` 对象？ | [ ] |
| ✅ 条件表达式是否使用 `CASE WHEN`（在 XML 中）？ | [ ] |
| ✅ 限制单条是否使用 `one()` 或 `page(1, 1)`？ | [ ] |
| ✅ JSON 查询是否在 XML 中使用 databaseId？ | [ ] |

### 1.3 代码示例

```java
// ❌ 错误
.apply("IF(status = 1, 'active', 'inactive') = 'active'")
.last("LIMIT 1")
.apply("JSON_EXTRACT(extra, '$.level') = 'vip'")

// ✅ 正确
.eq(User::getStatus, 1)  // 直接使用条件
page(1, 1)               // 或使用 one()
baseMapper.selectByExtraKey("level", "vip")  // 调用 XML 方法
```

---

## 2. 差异 SQL 检查

### 2.1 XML Mapper 检查

| 检查项 | 状态 |
|--------|------|
| ✅ 差异 SQL 是否都有对应的 MySQL 和 KingbaseES 版本？ | [ ] |
| ✅ databaseId 值是否正确（mysql / kingbase）？ | [ ] |
| ✅ KingbaseES 的 SQL 中是否正确使用双引号包裹保留字？ | [ ] |
| ✅ 是否有遗漏的数据库特定函数？ | [ ] |

### 2.2 需要 databaseId 的场景

| 场景 | MySQL 语法 | KingbaseES 语法 | 已处理 |
|------|------------|-----------------|--------|
| Upsert | `ON DUPLICATE KEY UPDATE` | `ON CONFLICT DO UPDATE` | [ ] |
| JSON 提取 | `JSON_EXTRACT()` | `->>` | [ ] |
| 日期格式化 | `DATE_FORMAT()` | `TO_CHAR()` | [ ] |
| 字符串聚合 | `GROUP_CONCAT()` | `STRING_AGG()` | [ ] |
| 随机函数 | `RAND()` | `RANDOM()` | [ ] |
| 日期加减 | `DATE_ADD()` | `+ INTERVAL` | [ ] |

### 2.3 通用替代方案

| 不推荐 | 推荐 | 原因 |
|--------|------|------|
| `IF(cond, a, b)` | `CASE WHEN cond THEN a ELSE b END` | 标准 SQL |
| `IFNULL(a, b)` | `COALESCE(a, b)` | 标准 SQL |
| `CURDATE()` | `CURRENT_DATE` | 标准 SQL |
| `YEAR(date)` | `EXTRACT(YEAR FROM date)` | 标准 SQL |

---

## 3. 测试覆盖检查

### 3.1 单元测试

| 检查项 | 状态 |
|--------|------|
| ✅ 差异 SQL 方法是否都有对应的测试用例？ | [ ] |
| ✅ 测试是否可以在 test-mysql 和 test-kingbase 两种配置下运行？ | [ ] |
| ✅ Upsert 是否测试了插入和更新两种场景？ | [ ] |
| ✅ 分页查询是否验证了分页参数正确传递？ | [ ] |

### 3.2 集成测试

| 检查项 | 状态 |
|--------|------|
| ✅ CI/CD 是否配置了 MySQL 和 KingbaseES 两种数据库的测试任务？ | [ ] |
| ✅ 测试数据库的 Schema 是否与生产环境一致？ | [ ] |
| ✅ 是否验证了自增 ID 正确回填？ | [ ] |

---

## 4. DDL 脚本检查

### 4.1 数据类型

| 检查项 | 状态 |
|--------|------|
| ✅ 自增主键是否使用 `BIGINT AUTO_INCREMENT` / `BIGSERIAL`？ | [ ] |
| ✅ 布尔类型是否统一处理（TINYINT vs BOOLEAN）？ | [ ] |
| ✅ JSON 类型是否正确（JSON vs JSONB）？ | [ ] |
| ✅ 日期时间类型是否一致（DATETIME vs TIMESTAMP）？ | [ ] |

### 4.2 表结构

| 检查项 | 状态 |
|--------|------|
| ✅ 表名是否避免使用保留字？如使用，是否正确引用？ | [ ] |
| ✅ 索引定义是否两种数据库都兼容？ | [ ] |
| ✅ 注释是否分别使用 COMMENT 和 COMMENT ON？ | [ ] |

---

## 5. 配置检查

### 5.1 应用配置

| 检查项 | 状态 |
|--------|------|
| ✅ `DatabaseIdProvider` 是否配置了 MySQL、KingbaseES、PostgreSQL 映射？ | [ ] |
| ✅ 分页插件是否使用自动识别模式（不指定 DbType）？ | [ ] |
| ✅ Profile 是否正确配置（mysql / kingbase）？ | [ ] |

### 5.2 启动验证

| 检查项 | 状态 |
|--------|------|
| ✅ 启动日志是否正确打印 DatabaseId？ | [ ] |
| ✅ 是否可以通过环境变量 `DB_TYPE` 切换数据库？ | [ ] |

---

## 6. 性能考量

| 检查项 | 状态 |
|--------|------|
| ✅ 批量操作是否使用 `batchSaveOrUpdate` 而非循环单条插入？ | [ ] |
| ✅ JSON 查询是否在必要时添加了索引（KingbaseES: GIN 索引）？ | [ ] |
| ✅ 复杂查询是否在两种数据库上都执行过 EXPLAIN？ | [ ] |

---

## 7. 快速检查命令

### 7.1 代码搜索

```bash
# 查找可能的 apply() 调用
grep -rn "\.apply(" --include="*.java" src/

# 查找可能的 last() 调用
grep -rn "\.last(" --include="*.java" src/

# 查找 MySQL 特有函数
grep -rn "IF(" --include="*.xml" src/
grep -rn "IFNULL(" --include="*.xml" src/
grep -rn "JSON_EXTRACT" --include="*.xml" src/

# 查找缺少 databaseId 的差异 SQL
grep -rn "ON DUPLICATE KEY" --include="*.xml" src/
grep -rn "ON CONFLICT" --include="*.xml" src/
```

### 7.2 测试运行

```bash
# 运行 MySQL 配置的测试
./mvnw test -Dspring.profiles.active=test-mysql

# 运行 KingbaseES 配置的测试
./mvnw test -Dspring.profiles.active=test-kingbase
```

---

## 8. 审查结论

| 项目 | 结果 |
|------|------|
| Wrapper 使用规范 | [ ] 通过 / [ ] 需修改 |
| 差异 SQL 处理 | [ ] 通过 / [ ] 需修改 |
| 测试覆盖 | [ ] 通过 / [ ] 需补充 |
| DDL 兼容性 | [ ] 通过 / [ ] 需修改 |
| 配置正确性 | [ ] 通过 / [ ] 需修改 |

### 备注

_（审查人填写发现的问题和建议）_

---

**审查人**: _______________
**审查日期**: _______________

---

## 9. iBatis 2.x 老项目专用检查

> 以下检查项适用于基于 Spring + Struts2 + iBatis 2.x 的老项目

### 9.1 方言文件检查

| 检查项 | 状态 |
|--------|------|
| ✅ 方言文件命名是否符合 `{dialect}_{通用文件名}.xml` 规范？ | [ ] |
| ✅ 方言文件的 `namespace` 是否与通用文件一致？ | [ ] |
| ✅ 方言文件中的 `statement id` 是否与通用文件完全匹配？ | [ ] |
| ✅ 方言文件是否只包含差异语句（不重复通用 SQL）？ | [ ] |
| ❌ 方言文件中是否混入了非当前方言的语法？ | [ ] |

### 9.2 iBatis 2.x XML 语法检查

| 检查项 | 状态 |
|--------|------|
| ✅ 参数占位符是否使用 `#value#` 格式（不是 `#{value}`）？ | [ ] |
| ✅ 动态 SQL 标签是否使用 iBatis 2.x 语法（`<isNotNull>` 而非 `<if>`）？ | [ ] |
| ✅ `<iterate>` 标签是否正确使用（而非 `<foreach>`）？ | [ ] |
| ✅ `<selectKey>` 是否在方言覆盖中正确处理了自增 ID？ | [ ] |
| ❌ 是否在 iBatis 2.x XML 中使用了 MyBatis 3.x 的标签语法？ | [ ] |

### 9.3 MySQL 特有语法排查（iBatis 2.x）

| 检查项 | 状态 |
|--------|------|
| ❌ 是否存在未覆盖的 `ON DUPLICATE KEY UPDATE`？ | [ ] |
| ❌ 是否存在未覆盖的 `LIMIT #offset#, #limit#`（两参数 LIMIT）？ | [ ] |
| ❌ 是否存在未覆盖的 `SELECT LAST_INSERT_ID()`？ | [ ] |
| ❌ 是否存在未替换的 `IFNULL()`（应改为 `COALESCE`）？ | [ ] |
| ❌ 是否存在未替换的 `IF()` 函数（应改为 `CASE WHEN`）？ | [ ] |
| ❌ 是否存在未覆盖的 `DATE_FORMAT()`？ | [ ] |
| ❌ 是否存在未覆盖的 `GROUP_CONCAT()`？ | [ ] |
| ❌ 是否存在未覆盖的 `JSON_EXTRACT()`？ | [ ] |

### 9.4 Spring 配置检查

| 检查项 | 状态 |
|--------|------|
| ✅ `applicationContext.xml` 是否使用 `DialectSqlMapClientFactoryBean`？ | [ ] |
| ✅ `mappingLocations` 是否配置了正确的通配符路径？ | [ ] |
| ✅ `sqlMapConfig.xml` 中的 `<sqlMap>` 引用是否与 `mappingLocations` 不冲突？ | [ ] |
| ✅ 数据源属性文件是否区分 MySQL 和 KingbaseES？ | [ ] |

### 9.5 iBatis 2.x 排查命令

```bash
# 查找 MySQL 特有语法
grep -rn "ON DUPLICATE KEY" --include="*.xml" src/
grep -rn "LAST_INSERT_ID" --include="*.xml" src/
grep -rn "IFNULL\b" --include="*.xml" src/
grep -rn "IF(" --include="*.xml" src/
grep -rn "DATE_FORMAT" --include="*.xml" src/
grep -rn "GROUP_CONCAT" --include="*.xml" src/
grep -rn "JSON_EXTRACT" --include="*.xml" src/

# 验证方言文件 namespace 一致性
for f in src/main/resources/sqlmap/postgresql_*.xml; do
    base=$(basename "$f" | sed 's/^postgresql_//')
    echo "=== $base ==="
    grep 'namespace=' "src/main/resources/sqlmap/$base" 2>/dev/null
    grep 'namespace=' "$f"
done

# 检查是否误用了 MyBatis 3.x 语法
grep -rn "#{" --include="*.xml" src/     # 应该是 #value# 格式
grep -rn "<if " --include="*.xml" src/    # 应该是 <isNotNull> 等
grep -rn "<foreach" --include="*.xml" src/ # 应该是 <iterate>
```
