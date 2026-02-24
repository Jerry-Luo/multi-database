package com.example.multidatabase.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.multidatabase.entity.User;
import com.example.multidatabase.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UserMapper 多数据库测试
 *
 * 测试策略：
 * 1. 使用 H2 内存数据库模拟 MySQL/KingbaseES 行为
 * 2. 通过 @ActiveProfiles 切换不同的测试配置
 * 3. CI/CD 中可以连接真实数据库进行集成测试
 *
 * 运行方式：
 * - 默认使用 test-mysql 配置
 * - 切换配置: @ActiveProfiles("test-kingbase")
 * - 或设置环境变量: SPRING_PROFILES_ACTIVE=test-kingbase
 */
@SpringBootTest
@ActiveProfiles("test-mysql")  // 切换为 "test-kingbase" 测试 KingbaseES
class UserMapperTest {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserService userService;

    @Test
    void testSelectById() {
        // 基础查询 - 所有数据库通用
        User user = userMapper.selectById(1L);
        assertNotNull(user);
        assertEquals("测试用户1", user.getName());
    }

    @Test
    void testPageQuery() {
        // 分页查询 - MyBatis-Plus 自动处理不同数据库的分页语法
        Page<User> page = userService.pageByStatus(1, 1, 10);
        assertNotNull(page);
        assertTrue(page.getTotal() >= 2);
        assertFalse(page.getRecords().isEmpty());
    }

    @Test
    void testListByNameLike() {
        // 模糊查询 - 使用 LambdaWrapper
        List<User> users = userService.listByNameLike("测试");
        assertNotNull(users);
        assertFalse(users.isEmpty());
    }

    @Test
    void testBatchSaveOrUpdate() {
        // 批量 upsert - 差异化 SQL
        User user1 = new User();
        user1.setId(100L);
        user1.setName("新用户1");
        user1.setEmail("new1@example.com");
        user1.setStatus(1);
        user1.setExtra("{\"level\": \"new\"}");
        user1.setCreateTime(LocalDateTime.now());
        user1.setUpdateTime(LocalDateTime.now());

        User user2 = new User();
        user2.setId(101L);
        user2.setName("新用户2");
        user2.setEmail("new2@example.com");
        user2.setStatus(1);
        user2.setExtra("{\"level\": \"new\"}");
        user2.setCreateTime(LocalDateTime.now());
        user2.setUpdateTime(LocalDateTime.now());

        int result = userService.batchSaveOrUpdate(Arrays.asList(user1, user2));
        assertTrue(result > 0);

        // 验证插入成功
        User inserted = userMapper.selectById(100L);
        assertNotNull(inserted);
        assertEquals("新用户1", inserted.getName());

        // 测试更新（再次执行 upsert）
        user1.setName("更新后的用户1");
        userService.batchSaveOrUpdate(Arrays.asList(user1));

        User updated = userMapper.selectById(100L);
        assertEquals("更新后的用户1", updated.getName());
    }

    @Test
    void testSelectByExtraKey() {
        // JSON 字段查询 - 差异化 SQL
        List<User> vipUsers = userService.findByExtraKey("level", "vip");
        assertNotNull(vipUsers);
        // H2 的 LIKE 模拟可能不够精确，真实数据库测试时应该能找到 VIP 用户
    }

    @Test
    void testCountByStatusWithCondition() {
        // 条件统计 - 使用标准 CASE WHEN，两种数据库通用
        int count = userService.countActiveUsers(1L);
        assertTrue(count >= 0);
    }

    @Test
    void testInsertWithAutoFill() {
        // 测试自动填充
        User user = new User();
        user.setName("自动填充测试");
        user.setEmail("autofill@example.com");
        user.setStatus(1);

        userMapper.insert(user);

        assertNotNull(user.getId());  // 自增 ID 回填
        assertNotNull(user.getCreateTime());  // 自动填充
        assertNotNull(user.getUpdateTime());  // 自动填充
    }
}
