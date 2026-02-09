package com.example.multidatabase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.multidatabase.entity.User;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户 Mapper
 *
 * 继承 BaseMapper 可直接使用 MyBatis-Plus 提供的通用 CRUD 方法
 * 差异化 SQL 在 UserMapper.xml 中通过 databaseId 区分
 */
public interface UserMapper extends BaseMapper<User> {

    /**
     * 批量 upsert（存在则更新，不存在则插入）
     *
     * 实现方式：XML 中使用 databaseId 区分
     * - MySQL: ON DUPLICATE KEY UPDATE
     * - KingbaseES: ON CONFLICT ... DO UPDATE
     */
    int batchSaveOrUpdate(@Param("list") List<User> users);

    /**
     * 根据 JSON 字段查询
     *
     * 实现方式：XML 中使用 databaseId 区分
     * - MySQL: JSON_EXTRACT(extra, '$.key')
     * - KingbaseES: extra::jsonb->>'key'
     */
    List<User> selectByExtraKey(@Param("key") String key, @Param("value") String value);

    /**
     * 条件统计（演示 CASE WHEN 替代 IF）
     *
     * 注意：这是通用 SQL，不需要 databaseId
     * 使用标准 SQL 的 CASE WHEN 而非 MySQL 特有的 IF 函数
     */
    int countByStatusWithCondition(@Param("status") Integer status, @Param("minId") Long minId);
}
