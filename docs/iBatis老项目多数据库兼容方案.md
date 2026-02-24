# iBatis 2.x 老项目多数据库兼容方案

> **版本**: 1.0
> **适用项目**: Spring + Struts2 + iBatis 2.x（如 zhgd-person）
> **适用数据库**: MySQL 8.x / KingbaseES V9
> **核心依赖**: `cn.pinming:database-dialect-ibatis:3.4.1-SNAPSHOT`

---

## 1. 背景与约束

### 1.1 业务背景

老项目（如 `zhgd-person`）基于 **Spring + Struts2 + iBatis 2.x** 架构，需要与新项目一样支持 MySQL 和 KingbaseES 双数据库部署。但 iBatis 2.x 没有 MyBatis 3.x 的 `databaseId` 机制，无法在同一 XML 文件中按数据库类型选择 SQL。

### 1.2 技术约束

| 约束 | 说明 |
|------|------|
| iBatis 2.x **没有** `databaseId` | 无法使用 MyBatis 3.x 的原生方言切换 |
| Spring ORM 3.2.x | `SqlMapClientFactoryBean` 在 Spring 4.0 被移除，老项目锁定在此版本 |
| XML 配置 | 老项目使用 `applicationContext.xml`，非注解/Spring Boot |
| commons-dbcp 1.2.2 | 连接池，方言检测依赖 `BasicDataSource.getUrl()` |
| 已有内部库 | `cn.pinming:database-dialect-ibatis:3.4.1-SNAPSHOT` 已实现方言切换 |

### 1.3 与新项目方案的对比

| 维度 | 新项目（MyBatis-Plus） | 老项目（iBatis 2.x） |
|------|----------------------|---------------------|
| 方言识别 | `DatabaseIdProvider` + `getDatabaseProductName()` | 从 JDBC URL 正则提取 |
| SQL 切换 | 同一文件内 `databaseId` 属性 | **文件级覆盖**（方言文件替换通用文件中的同名语句） |
| 分页处理 | `PaginationInnerInterceptor` 自动处理 | 需手动编写方言覆盖 |
| 配置方式 | Spring Boot Profile + YAML | Spring XML + properties 文件 |

---

## 2. 改造原理

### 2.1 DialectSqlMapClientFactoryBean 工作机制

`DialectSqlMapClientFactoryBean` 扩展了 Spring 的 `SqlMapClientFactoryBean`，在初始化阶段完成方言适配：

```
┌─────────────────────────────────────────────────────┐
│          DialectSqlMapClientFactoryBean              │
│                                                      │
│  1. 读取 DataSource → 获取 JDBC URL                  │
│  2. 正则 jdbc:([a-z]+):// 提取方言标识               │
│     - jdbc:mysql://  → mysql                         │
│     - jdbc:postgresql://  → postgresql               │
│  3. 扫描 mappingLocations 中所有 XML 文件            │
│  4. 分类：                                           │
│     ┌─────────────────┐  ┌──────────────────────┐   │
│     │ 通用文件         │  │ 方言文件              │   │
│     │ UserMapper.xml   │  │ mysql_UserMapper.xml  │   │
│     │                  │  │ postgresql_XXX.xml    │   │
│     └─────────────────┘  └──────────────────────┘   │
│  5. 先加载通用 SQL map                               │
│  6. 再加载**当前方言**的覆盖文件                      │
│     → 按 statement ID 匹配，替换 SQL                 │
│  7. 非当前方言的文件被忽略                            │
└─────────────────────────────────────────────────────┘
```

### 2.2 方言识别规则

```
JDBC URL                          → 提取的方言标识
────────────────────────────────────────────────────
jdbc:mysql://host:3306/db         → mysql
jdbc:postgresql://host:54321/db   → postgresql
jdbc:kingbase8://host:54321/db    → kingbase8
```

> **关键点**：KingbaseES V9 使用 PostgreSQL 兼容驱动时，JDBC URL 是 `jdbc:postgresql://...`，因此方言标识为 `postgresql`，方言覆盖文件前缀也用 `postgresql_`。

### 2.3 SQL 覆盖机制

```
UserMapper.xml 中定义：
  - getUserById (SELECT)
  - saveOrUpdate (INSERT)
  - deleteUser (DELETE)

postgresql_UserMapper.xml 中定义：
  - saveOrUpdate (INSERT)   ← 仅覆盖这一个

最终效果（postgresql 环境）：
  - getUserById   → 来自 UserMapper.xml（通用）
  - saveOrUpdate  → 来自 postgresql_UserMapper.xml（覆盖）
  - deleteUser    → 来自 UserMapper.xml（通用）
```

---

## 3. Step-by-Step 改造步骤

### Step 1: 添加 Maven 依赖

在老项目 `pom.xml` 中添加：

```xml
<dependency>
    <groupId>cn.pinming</groupId>
    <artifactId>database-dialect-ibatis</artifactId>
    <version>3.4.1-SNAPSHOT</version>
</dependency>
```

### Step 2: 修改 Spring XML 配置

将 `applicationContext.xml` 中的 `SqlMapClientFactoryBean` 替换为 `DialectSqlMapClientFactoryBean`。

**修改前：**

```xml
<bean id="sqlMapClient"
      class="org.springframework.orm.ibatis.SqlMapClientFactoryBean">
    <property name="configLocation" value="classpath:sqlMapConfig.xml"/>
    <property name="dataSource" ref="dataSource"/>
</bean>
```

**修改后：**

```xml
<bean id="sqlMapClient"
      class="cn.pinming.core.database.dialect.ibatis.DialectSqlMapClientFactoryBean">
    <property name="configLocation" value="classpath:sqlMapConfig.xml"/>
    <property name="dataSource" ref="dataSource"/>
    <property name="mappingLocations" value="classpath:sqlmap/**/*.xml"/>
</bean>
```

**关键变更说明：**

| 属性 | 说明 |
|------|------|
| `class` | 替换为 `DialectSqlMapClientFactoryBean` |
| `mappingLocations` | 新增，使用通配符让库能扫描到方言文件 |

> **注意**：如果原来靠 `sqlMapConfig.xml` 中逐个 `<sqlMap resource="..."/>` 引用 SQL map 文件，添加 `mappingLocations` 后需要确保不重复加载。建议改为通配符扫描，并清理 `sqlMapConfig.xml` 中的 `<sqlMap>` 引用。

### Step 3: 配置多环境数据源

在属性文件中按环境区分数据源配置。

**jdbc-mysql.properties：**

```properties
jdbc.driver=com.mysql.jdbc.Driver
jdbc.url=jdbc:mysql://localhost:3306/app?useUnicode=true&characterEncoding=utf8
jdbc.username=root
jdbc.password=root
```

**jdbc-kingbase.properties：**

```properties
jdbc.driver=org.postgresql.Driver
jdbc.url=jdbc:postgresql://localhost:54321/app?currentSchema=public
jdbc.username=system
jdbc.password=system
```

**applicationContext.xml 中引用属性文件：**

```xml
<bean class="org.springframework.beans.factory.config.PropertyPlaceholderConfigurer">
    <property name="locations">
        <value>classpath:jdbc.properties</value>
    </property>
</bean>

<bean id="dataSource" class="org.apache.commons.dbcp.BasicDataSource" destroy-method="close">
    <property name="driverClassName" value="${jdbc.driver}"/>
    <property name="url" value="${jdbc.url}"/>
    <property name="username" value="${jdbc.username}"/>
    <property name="password" value="${jdbc.password}"/>
</bean>
```

**切换方式**：通过构建参数或部署时替换 `jdbc.properties` 文件内容来控制使用哪种数据库。例如：

```bash
# MySQL 环境
cp jdbc-mysql.properties jdbc.properties

# KingbaseES 环境
cp jdbc-kingbase.properties jdbc.properties
```

或使用 Maven Profile 在构建时选择：

```xml
<profiles>
    <profile>
        <id>mysql</id>
        <activation><activeByDefault>true</activeByDefault></activation>
        <build>
            <resources>
                <resource>
                    <directory>src/main/resources/env/mysql</directory>
                </resource>
            </resources>
        </build>
    </profile>
    <profile>
        <id>kingbase</id>
        <build>
            <resources>
                <resource>
                    <directory>src/main/resources/env/kingbase</directory>
                </resource>
            </resources>
        </build>
    </profile>
</profiles>
```

### Step 4: 编写方言覆盖文件

#### 4.1 文件命名规范

```
resources/sqlmap/
├── UserMapper.xml                 # 通用 SQL（所有数据库共用）
├── mysql_UserMapper.xml           # MySQL 专用（仅在需要时创建）
├── postgresql_UserMapper.xml      # KingbaseES 专用（仅包含差异语句）
├── OrderMapper.xml                # 通用 SQL
└── postgresql_OrderMapper.xml     # KingbaseES 专用
```

**规则：**
- 通用文件：包含**所有语句**，默认使用 MySQL 语法
- 方言文件：前缀为 `{dialect}_`，**只包含需要覆盖的语句**
- 如果某个 Mapper 的所有 SQL 都是标准 SQL，则不需要方言文件
- KingbaseES 使用 PostgreSQL 驱动时，前缀为 `postgresql_`

#### 4.2 示例：通用文件

```xml
<!-- UserMapper.xml -->
<sqlMap namespace="User">

    <!-- 通用查询，无需覆盖 -->
    <select id="getUserById" parameterClass="long" resultClass="User">
        SELECT id, name, email, status FROM t_user WHERE id = #value#
    </select>

    <!-- 通用查询，使用标准 SQL -->
    <select id="getActiveUsers" parameterClass="map" resultClass="User">
        SELECT id, name, COALESCE(email, '') AS email
        FROM t_user
        WHERE status = 1
        ORDER BY create_time DESC
    </select>

    <!-- 以下语句包含 MySQL 特有语法，需要方言覆盖 -->
    <insert id="saveOrUpdate" parameterClass="User">
        INSERT INTO t_user(id, name, status)
        VALUES(#id#, #name#, #status#)
        ON DUPLICATE KEY UPDATE
            name = #name#, status = #status#
    </insert>

    <select id="getUserList" parameterClass="map" resultClass="User">
        SELECT id, name, status FROM t_user
        WHERE status = #status#
        LIMIT #offset#, #limit#
    </select>

    <select id="getUserCreateDate" parameterClass="long" resultClass="string">
        SELECT DATE_FORMAT(create_time, '%Y-%m-%d') FROM t_user WHERE id = #value#
    </select>

</sqlMap>
```

#### 4.3 示例：方言覆盖文件

```xml
<!-- postgresql_UserMapper.xml -->
<sqlMap namespace="User">

    <!-- 覆盖 Upsert：ON CONFLICT 替代 ON DUPLICATE KEY -->
    <insert id="saveOrUpdate" parameterClass="User">
        INSERT INTO t_user(id, name, status)
        VALUES(#id#, #name#, #status#)
        ON CONFLICT (id) DO UPDATE SET
            name = EXCLUDED.name, status = EXCLUDED.status
    </insert>

    <!-- 覆盖分页：LIMIT/OFFSET 参数顺序不同 -->
    <select id="getUserList" parameterClass="map" resultClass="User">
        SELECT id, name, status FROM t_user
        WHERE status = #status#
        LIMIT #limit# OFFSET #offset#
    </select>

    <!-- 覆盖日期格式化：TO_CHAR 替代 DATE_FORMAT -->
    <select id="getUserCreateDate" parameterClass="long" resultClass="string">
        SELECT TO_CHAR(create_time, 'YYYY-MM-DD') FROM t_user WHERE id = #value#
    </select>

</sqlMap>
```

> **注意**：方言文件中的 `namespace` 必须与通用文件一致，`id` 必须完全匹配，否则覆盖不会生效。

### Step 5: 排查现有 SQL 中的数据库差异

从现有 SQL map 文件中排查以下 MySQL 特有语法，为每处差异创建方言覆盖：

| 差异类型 | MySQL 语法 | PostgreSQL 替代 | 处理方式 |
|----------|-----------|----------------|----------|
| Upsert | `ON DUPLICATE KEY UPDATE` | `ON CONFLICT DO UPDATE` | 方言覆盖 |
| 分页 | `LIMIT #offset#, #limit#` | `LIMIT #limit# OFFSET #offset#` | 方言覆盖 |
| 自增 ID 获取 | `SELECT LAST_INSERT_ID()` | `RETURNING id` 或序列 | 方言覆盖 |
| 条件函数 | `IF(cond, a, b)` | `CASE WHEN ... THEN ... ELSE ... END` | 改通用文件用 CASE（推荐），或方言覆盖 |
| 空值函数 | `IFNULL(a, b)` | `COALESCE(a, b)` | 改通用文件用 COALESCE（推荐） |
| JSON 查询 | `JSON_EXTRACT()` | `->>` 操作符 | 方言覆盖 |
| 日期格式化 | `DATE_FORMAT()` | `TO_CHAR()` | 方言覆盖 |
| 字符串聚合 | `GROUP_CONCAT()` | `STRING_AGG()` | 方言覆盖 |
| 保留字表名 | 反引号 `` `user` `` | 双引号 `"user"` 或改名 `t_user` | DDL + SQL 统一处理 |
| 正则匹配 | `REGEXP` | `~` 或 `SIMILAR TO` | 方言覆盖 |

**排查命令：**

```bash
# 在老项目中搜索 MySQL 特有语法
grep -rn "ON DUPLICATE KEY" --include="*.xml" src/
grep -rn "LAST_INSERT_ID" --include="*.xml" src/
grep -rn "IFNULL\b" --include="*.xml" src/
grep -rn "IF(" --include="*.xml" src/
grep -rn "DATE_FORMAT" --include="*.xml" src/
grep -rn "GROUP_CONCAT" --include="*.xml" src/
grep -rn "JSON_EXTRACT" --include="*.xml" src/
grep -rn "LIMIT.*#.*#.*,.*#.*#" --include="*.xml" src/
grep -rn "REGEXP" --include="*.xml" src/
```

**推荐策略：**
- `IFNULL` → 直接改通用文件为 `COALESCE`（标准 SQL，两个数据库都支持）
- `IF()` → 直接改通用文件为 `CASE WHEN`（标准 SQL）
- 其他差异 → 创建方言覆盖文件

### Step 6: DDL 脚本

为 KingbaseES 准备对应的建表脚本。参照以下转换规则：

| MySQL | KingbaseES | 说明 |
|-------|-----------|------|
| `BIGINT AUTO_INCREMENT` | `BIGSERIAL` | 自增主键 |
| `TINYINT` | `SMALLINT` | KingbaseES 无 TINYINT |
| `DATETIME` | `TIMESTAMP` | 日期时间类型 |
| `LONGTEXT` | `TEXT` | 长文本 |
| `BLOB` / `LONGBLOB` | `BYTEA` | 二进制数据 |
| `JSON` | `JSONB` | JSON 类型 |
| `` `表名` `` | `"表名"` | 保留字引用方式 |
| `COMMENT '注释'` | `COMMENT ON ... IS '注释'` | 注释语法 |
| `ENGINE=InnoDB` | 无需指定 | 存储引擎 |
| `DEFAULT CHARSET=utf8mb4` | 无需指定（创建库时设置） | 字符集 |

---

## 4. 方言文件编写规范

### 4.1 必须遵守的规则

1. **namespace 一致**：方言文件的 `namespace` 必须与通用文件完全一致
2. **statement id 一致**：被覆盖的语句 `id` 必须与通用文件中的完全匹配
3. **只包含差异**：方言文件中不要重复通用 SQL，只放需要覆盖的语句
4. **文件命名**：`{dialect}_{通用文件名}.xml`，如 `postgresql_UserMapper.xml`
5. **一对一关系**：方言文件与通用文件一一对应，不要跨 namespace 覆盖

### 4.2 iBatis 2.x 动态 SQL 标签注意事项

iBatis 2.x 使用与 MyBatis 3.x 不同的动态 SQL 标签，方言覆盖文件中也需使用 iBatis 2.x 语法：

| iBatis 2.x 标签 | 说明 | 注意事项 |
|-----------------|------|---------|
| `<dynamic>` | 动态 SQL 容器 | 可配合 `prepend` 属性 |
| `<isNotNull>` | 判断非空 | 替代 MyBatis 3.x 的 `<if test="x != null">` |
| `<isNotEmpty>` | 判断非空且非空字符串 | 替代 `<if test="x != null and x != ''">` |
| `<isEqual>` | 等值判断 | `property`, `compareValue` 属性 |
| `<iterate>` | 遍历集合 | 替代 MyBatis 3.x 的 `<foreach>` |
| `#value#` | 参数占位符 | 不是 MyBatis 3.x 的 `#{value}` |
| `$value$` | 字符串替换（不安全） | 不是 MyBatis 3.x 的 `${value}` |

**示例：带动态 SQL 的方言覆盖**

```xml
<!-- 通用文件 UserMapper.xml -->
<select id="searchUsers" parameterClass="map" resultClass="User">
    SELECT id, name, status FROM t_user
    <dynamic prepend="WHERE">
        <isNotEmpty prepend="AND" property="name">
            name LIKE CONCAT('%', #name#, '%')
        </isNotEmpty>
        <isNotNull prepend="AND" property="status">
            status = #status#
        </isNotNull>
    </dynamic>
    LIMIT #offset#, #limit#
</select>

<!-- 方言覆盖 postgresql_UserMapper.xml -->
<select id="searchUsers" parameterClass="map" resultClass="User">
    SELECT id, name, status FROM t_user
    <dynamic prepend="WHERE">
        <isNotEmpty prepend="AND" property="name">
            name LIKE '%' || #name# || '%'
        </isNotEmpty>
        <isNotNull prepend="AND" property="status">
            status = #status#
        </isNotNull>
    </dynamic>
    LIMIT #limit# OFFSET #offset#
</select>
```

### 4.3 iBatis 2.x 参数绑定语法

| 语法 | 说明 | 用途 |
|------|------|------|
| `#value#` | 预编译参数（PreparedStatement） | 安全，推荐使用 |
| `#propertyName#` | 按属性名绑定 | JavaBean 或 Map |
| `#propertyName:jdbcType#` | 指定 JDBC 类型 | 可能为 NULL 的参数 |
| `$value$` | 字符串直接替换 | **不安全，仅用于表名/列名动态拼接** |

> **注意**：方言覆盖文件中的参数绑定方式必须与通用文件保持一致，否则可能导致运行时参数映射错误。

---

## 5. 常见问题 FAQ

### Q1: DialectSqlMapClientFactoryBean 如何判断当前数据库类型？

通过 JDBC URL 正则 `jdbc:([a-z]+)://` 提取方言标识。例如：
- `jdbc:mysql://...` → 方言标识 `mysql`
- `jdbc:postgresql://...` → 方言标识 `postgresql`

不依赖 `DatabaseMetaData.getDatabaseProductName()`，而是直接从 URL 解析。

### Q2: KingbaseES 为什么用 `postgresql_` 前缀而不是 `kingbase_`？

KingbaseES V9 使用 PostgreSQL 兼容驱动时，JDBC URL 为 `jdbc:postgresql://...`，因此方言标识为 `postgresql`。如果使用 KingbaseES 原生驱动（`jdbc:kingbase8://...`），则前缀应为 `kingbase8_`。需要根据实际使用的驱动来决定前缀。

### Q3: 如果通用文件和方言文件的 namespace 不一致会怎样？

方言文件中的语句会被当作独立的新语句注册，而不是覆盖通用文件中的同名语句。这通常会导致运行时找不到正确的 SQL 或执行错误的 SQL。

### Q4: 能否只用方言文件，不用通用文件？

不可以。`DialectSqlMapClientFactoryBean` 的覆盖机制依赖先加载通用文件、再用方言文件替换。如果没有通用文件，方言文件中的语句会直接注册，但在另一种数据库环境下会缺少对应语句。

### Q5: 分页为什么不能自动处理？

iBatis 2.x 没有类似 MyBatis-Plus 的 `PaginationInnerInterceptor`。分页 SQL 是开发者手写在 XML 中的，MySQL 的 `LIMIT offset, limit` 和 PostgreSQL 的 `LIMIT limit OFFSET offset` 参数顺序不同，必须通过方言覆盖处理。

### Q6: `sqlMapConfig.xml` 中的 `<sqlMap>` 引用和 `mappingLocations` 会冲突吗？

可能会。如果 `sqlMapConfig.xml` 中已经通过 `<sqlMap resource="sqlmap/UserMapper.xml"/>` 引用了文件，而 `mappingLocations` 的通配符又扫描到了同一文件，会导致重复加载错误。

**解决方案**（二选一）：
1. 清理 `sqlMapConfig.xml` 中的 `<sqlMap>` 引用，完全依赖 `mappingLocations` 通配符
2. 保留 `sqlMapConfig.xml` 中的引用，`mappingLocations` 只匹配方言文件：`classpath:sqlmap/*_*.xml`

### Q7: 老项目没有用 `commons-dbcp`，用的是其他连接池怎么办？

`DialectSqlMapClientFactoryBean` 通过 `DataSource` 接口获取连接，不依赖特定的连接池实现。只要 `DataSource` 能返回有效连接，方言检测就能正常工作。关键是 JDBC URL 能被正确解析。

### Q8: 如何验证方言覆盖是否生效？

启动时查看日志输出：

```
======mybatis数据库方言: postgresql 加载成功
```

如果没有看到此日志，说明方言检测或文件加载有问题。可以检查：
1. JDBC URL 格式是否正确
2. 方言文件是否在 `mappingLocations` 扫描范围内
3. 方言文件前缀是否与 JDBC URL 中的方言标识匹配

### Q9: iBatis 2.x 的 `<selectKey>` 在两种数据库下有差异吗？

有。MySQL 通常使用 `LAST_INSERT_ID()` 获取自增 ID，PostgreSQL 使用序列（`nextval` / `currval`）或 `RETURNING` 子句。这是需要方言覆盖的典型场景：

```xml
<!-- 通用文件（MySQL） -->
<insert id="insertUser" parameterClass="User">
    <selectKey keyProperty="id" resultClass="long">
        SELECT LAST_INSERT_ID()
    </selectKey>
    INSERT INTO t_user(name, status) VALUES(#name#, #status#)
</insert>

<!-- postgresql 覆盖 -->
<insert id="insertUser" parameterClass="User">
    <selectKey keyProperty="id" resultClass="long">
        SELECT currval('t_user_id_seq')
    </selectKey>
    INSERT INTO t_user(name, status) VALUES(#name#, #status#)
</insert>
```

### Q10: 能否在老项目中引入 MyBatis 3.x 替代 iBatis 2.x？

技术上可行但风险较大。iBatis 2.x 到 MyBatis 3.x 的迁移涉及：
- 所有 XML 标签语法变更（`<isNotNull>` → `<if>`，`<iterate>` → `<foreach>` 等）
- 参数绑定语法变更（`#value#` → `#{value}`）
- Java API 完全不同（`SqlMapClient` → `SqlSession`）
- Spring 集成方式不同

建议优先使用 `database-dialect-ibatis` 库在 iBatis 2.x 框架下实现多数据库兼容，而非强行升级框架。

---

## 6. 验证清单

### 6.1 启动验证

- [ ] 启动日志打印 `======mybatis数据库方言: postgresql 加载成功`（KingbaseES 环境）
- [ ] 启动日志打印 `======mybatis数据库方言: mysql 加载成功`（MySQL 环境）
- [ ] 无 SQL map 文件重复加载错误
- [ ] 无 namespace 冲突错误

### 6.2 功能验证

- [ ] 通用 SQL（无差异）在两种数据库都能正常执行
- [ ] Upsert 语句在两种数据库都能正确执行（新增和更新场景）
- [ ] 分页查询在两种数据库返回结果一致
- [ ] 日期格式化输出结果一致
- [ ] 自增 ID 在两种数据库都能正确回填
- [ ] 带动态 SQL 的查询在两种数据库都能正常执行

### 6.3 回归测试

- [ ] 所有现有功能在 MySQL 上仍正常工作
- [ ] 所有需要覆盖的 SQL 都有对应的方言文件
- [ ] 方言文件的 namespace 和 statement id 与通用文件一致

---

## 7. 参考资料

- [iBatis 2.x 开发指南](https://ibatis.apache.org/docs/java/pdf/iBATIS-SqlMaps-2_en.pdf)
- [Spring ORM - SqlMapClientFactoryBean](https://docs.spring.io/spring-framework/docs/3.2.x/javadoc-api/org/springframework/orm/ibatis/SqlMapClientFactoryBean.html)
- [多数据库兼容设计方案](./多数据库兼容设计方案.md)（新项目 MyBatis-Plus 方案）
- [MySQL-KingbaseES 差异速查表](./MySQL-KingbaseES差异速查表.md)
