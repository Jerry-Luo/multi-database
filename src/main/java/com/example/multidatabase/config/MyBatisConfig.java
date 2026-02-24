package com.example.multidatabase.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.mapping.VendorDatabaseIdProvider;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.Properties;

/**
 * MyBatis-Plus 多数据库兼容配置
 *
 * 核心机制：通过 DatabaseIdProvider 自动识别数据库类型，
 * 在 XML Mapper 中使用 databaseId 属性区分不同数据库的 SQL 实现。
 */
@Slf4j
@Configuration
public class MyBatisConfig implements ApplicationRunner {

    private final DataSource dataSource;

    public MyBatisConfig(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * DatabaseIdProvider：根据数据库产品名称返回对应的 databaseId
     *
     * 工作原理：
     * 1. MyBatis 启动时调用 DatabaseMetaData.getDatabaseProductName()
     * 2. 在 properties 中查找匹配的 key（支持部分匹配）
     * 3. 返回对应的 value 作为 databaseId
     * 4. XML 中带有 databaseId 属性的语句只在匹配时生效
     */
    @Bean
    public VendorDatabaseIdProvider databaseIdProvider() {
        VendorDatabaseIdProvider provider = new VendorDatabaseIdProvider();
        Properties props = new Properties();

        // MySQL 数据库
        props.setProperty("MySQL", "mysql");

        // KingbaseES 数据库（可能返回 "KingbaseES" 或 "PostgreSQL"）
        props.setProperty("KingbaseES", "kingbase");
        props.setProperty("PostgreSQL", "kingbase");  // KingbaseES V9 使用 PG 协议时

        // H2 数据库（用于测试）
        props.setProperty("H2", "h2");

        provider.setProperties(props);
        return provider;
    }

    /**
     * MyBatis-Plus 分页插件
     *
     * 注意：不指定 DbType，让插件自动识别数据库类型
     * 这样可以自动处理 MySQL 的 LIMIT offset,size 和 PostgreSQL 的 LIMIT size OFFSET offset
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 分页插件 - 自动识别数据库类型
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }

    /**
     * 应用启动时打印数据库类型，便于运维排查
     */
    @Override
    public void run(ApplicationArguments args) {
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            String productName = metaData.getDatabaseProductName();
            String productVersion = metaData.getDatabaseProductVersion();
            String databaseId = databaseIdProvider().getDatabaseId(dataSource);

            log.info("========================================");
            log.info("数据库连接信息:");
            log.info("  产品名称: {}", productName);
            log.info("  产品版本: {}", productVersion);
            log.info("  DatabaseId: {}", databaseId);
            log.info("  JDBC URL: {}", metaData.getURL());
            log.info("========================================");
        } catch (Exception e) {
            log.error("获取数据库信息失败", e);
        }
    }
}
