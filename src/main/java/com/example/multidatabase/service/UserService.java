package com.example.multidatabase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.multidatabase.entity.User;
import com.example.multidatabase.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户 Service
 *
 * 核心原则：Service 层完全不感知数据库差异
 * - 使用 MyBatis-Plus 的 Wrapper 构建查询条件
 * - 禁止使用 apply() / last() 等可能引入数据库特定 SQL 的方法
 */
@Service
public class UserService extends ServiceImpl<UserMapper, User> {

    /**
     * 分页查询
     *
     * 使用 MyBatis-Plus 的 Page 对象，分页插件会自动处理不同数据库的分页语法：
     * - MySQL: LIMIT offset, size
     * - KingbaseES: LIMIT size OFFSET offset
     */
    public Page<User> pageByStatus(Integer status, int pageNum, int pageSize) {
        Page<User> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getCreateTime);
        return page(page, wrapper);
    }

    /**
     * 根据条件查询列表
     *
     * 允许使用的 Wrapper 方法：
     * ✅ eq(), ne(), like(), in(), between(), isNull(), isNotNull()
     * ✅ orderByAsc(), orderByDesc(), last() 仅用于 "FOR UPDATE"
     * ❌ apply() - 可能引入数据库特定函数
     * ❌ last("LIMIT 1") - 应使用 page(1, 1) 或 one() 替代
     */
    public List<User> listByNameLike(String nameLike) {
        return list(new LambdaQueryWrapper<User>()
                .like(User::getName, nameLike)
                .eq(User::getStatus, 1));
    }

    /**
     * 批量保存或更新
     *
     * 调用 Mapper 层的差异化 SQL 实现
     * Service 层无需关心具体的 upsert 语法差异
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchSaveOrUpdate(List<User> users) {
        if (users == null || users.isEmpty()) {
            return 0;
        }
        return baseMapper.batchSaveOrUpdate(users);
    }

    /**
     * 根据 JSON 字段查询
     *
     * 调用 Mapper 层的差异化 SQL 实现
     * Service 层无需关心 JSON 查询语法差异
     */
    public List<User> findByExtraKey(String key, String value) {
        return baseMapper.selectByExtraKey(key, value);
    }

    /**
     * 条件统计
     *
     * 使用标准 SQL 的 CASE WHEN，两种数据库通用
     */
    public int countActiveUsers(Long minId) {
        return baseMapper.countByStatusWithCondition(1, minId);
    }
}
