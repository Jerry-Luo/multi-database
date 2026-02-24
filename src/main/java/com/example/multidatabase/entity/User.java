package com.example.multidatabase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体示例
 *
 * 说明：
 * - @TableId(type = IdType.AUTO): 使用数据库自增主键
 * - @TableField(fill = ...): 自动填充时间字段，避免使用数据库函数
 * - 表名使用 t_user 而非 user，避免 PostgreSQL/KingbaseES 保留字冲突
 */
@Data
@TableName("t_user")
public class User {

    /**
     * 主键 - 数据库自增
     * MySQL: AUTO_INCREMENT
     * KingbaseES: BIGSERIAL
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户名
     */
    private String name;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 状态：0-禁用，1-启用
     */
    private Integer status;

    /**
     * 扩展信息（JSON 格式）
     * 注意：JSON 字段的查询需要使用 databaseId 区分不同数据库的语法
     */
    private String extra;

    /**
     * 创建时间 - 使用 Java 层自动填充
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间 - 使用 Java 层自动填充
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 逻辑删除标记
     */
    @TableLogic
    private Integer deleted;
}
