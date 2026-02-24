package com.example.multidatabase.controller;

import com.example.multidatabase.dto.Result;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.mapping.VendorDatabaseIdProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统信息 API
 */
@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemController {

    private final DataSource dataSource;
    private final VendorDatabaseIdProvider databaseIdProvider;

    /**
     * 获取数据库信息
     * GET /api/system/database
     *
     * 用于验证当前连接的数据库类型
     */
    @GetMapping("/database")
    public Result<Map<String, String>> getDatabaseInfo() {
        Map<String, String> info = new LinkedHashMap<>();

        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();

            info.put("productName", metaData.getDatabaseProductName());
            info.put("productVersion", metaData.getDatabaseProductVersion());
            info.put("databaseId", databaseIdProvider.getDatabaseId(dataSource));
            info.put("jdbcUrl", metaData.getURL());
            info.put("driverName", metaData.getDriverName());
            info.put("driverVersion", metaData.getDriverVersion());
        } catch (Exception e) {
            info.put("error", e.getMessage());
        }

        return Result.success(info);
    }

    /**
     * 健康检查
     * GET /api/system/health
     */
    @GetMapping("/health")
    public Result<String> health() {
        return Result.success("OK");
    }
}
