package com.example.multidatabase.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.multidatabase.dto.*;
import com.example.multidatabase.entity.User;
import com.example.multidatabase.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户管理 RESTful API
 *
 * 设计原则：
 * 1. Controller 层只负责参数校验和结果封装
 * 2. 业务逻辑全部在 Service 层
 * 3. Controller 不感知数据库差异
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // ==================== 基础 CRUD ====================

    /**
     * 创建用户
     * POST /api/users
     */
    @PostMapping
    public Result<User> create(@Valid @RequestBody UserCreateRequest request) {
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setStatus(request.getStatus());
        user.setExtra(request.getExtra());

        userService.save(user);
        return Result.success(user);
    }

    /**
     * 根据 ID 查询用户
     * GET /api/users/{id}
     */
    @GetMapping("/{id}")
    public Result<User> getById(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }
        return Result.success(user);
    }

    /**
     * 更新用户
     * PUT /api/users/{id}
     */
    @PutMapping("/{id}")
    public Result<User> update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }

        if (StringUtils.hasText(request.getName())) {
            user.setName(request.getName());
        }
        if (StringUtils.hasText(request.getEmail())) {
            user.setEmail(request.getEmail());
        }
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        if (request.getExtra() != null) {
            user.setExtra(request.getExtra());
        }

        userService.updateById(user);
        return Result.success(user);
    }

    /**
     * 删除用户（逻辑删除）
     * DELETE /api/users/{id}
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        boolean removed = userService.removeById(id);
        if (!removed) {
            return Result.error(404, "用户不存在");
        }
        return Result.success();
    }

    // ==================== 列表与分页 ====================

    /**
     * 分页查询用户
     * GET /api/users?pageNum=1&pageSize=10&status=1&name=张
     */
    @GetMapping
    public Result<PageResult<User>> page(UserQueryRequest request) {
        Page<User> page = new Page<>(request.getPageNum(), request.getPageSize());

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .like(StringUtils.hasText(request.getName()), User::getName, request.getName())
                .like(StringUtils.hasText(request.getEmail()), User::getEmail, request.getEmail())
                .eq(request.getStatus() != null, User::getStatus, request.getStatus())
                .orderByDesc(User::getCreateTime);

        userService.page(page, wrapper);
        return Result.success(PageResult.from(page));
    }

    /**
     * 查询所有启用的用户
     * GET /api/users/active
     */
    @GetMapping("/active")
    public Result<List<User>> listActive() {
        List<User> users = userService.list(
                new LambdaQueryWrapper<User>()
                        .eq(User::getStatus, 1)
                        .orderByDesc(User::getCreateTime)
        );
        return Result.success(users);
    }

    // ==================== 批量操作 ====================

    /**
     * 批量创建/更新用户（Upsert）
     * POST /api/users/batch
     *
     * 演示差异化 SQL：MySQL 用 ON DUPLICATE KEY，KingbaseES 用 ON CONFLICT
     */
    @PostMapping("/batch")
    public Result<Integer> batchSaveOrUpdate(@RequestBody List<User> users) {
        int count = userService.batchSaveOrUpdate(users);
        return Result.success(count);
    }

    /**
     * 批量删除用户
     * DELETE /api/users/batch?ids=1,2,3
     */
    @DeleteMapping("/batch")
    public Result<Boolean> batchDelete(@RequestParam List<Long> ids) {
        boolean removed = userService.removeByIds(ids);
        return Result.success(removed);
    }

    // ==================== 特殊查询 ====================

    /**
     * 根据 JSON 字段查询
     * GET /api/users/by-extra?key=level&value=vip
     *
     * 演示差异化 SQL：MySQL 用 JSON_EXTRACT，KingbaseES 用 ->> 操作符
     */
    @GetMapping("/by-extra")
    public Result<List<User>> findByExtra(
            @RequestParam String key,
            @RequestParam String value) {
        List<User> users = userService.findByExtraKey(key, value);
        return Result.success(users);
    }

    /**
     * 统计活跃用户数
     * GET /api/users/count/active?minId=100
     */
    @GetMapping("/count/active")
    public Result<Integer> countActive(@RequestParam(defaultValue = "0") Long minId) {
        int count = userService.countActiveUsers(minId);
        return Result.success(count);
    }

    // ==================== 状态操作 ====================

    /**
     * 启用用户
     * PATCH /api/users/{id}/enable
     */
    @PatchMapping("/{id}/enable")
    public Result<Void> enable(@PathVariable Long id) {
        User user = new User();
        user.setId(id);
        user.setStatus(1);
        boolean updated = userService.updateById(user);
        if (!updated) {
            return Result.error(404, "用户不存在");
        }
        return Result.success();
    }

    /**
     * 禁用用户
     * PATCH /api/users/{id}/disable
     */
    @PatchMapping("/{id}/disable")
    public Result<Void> disable(@PathVariable Long id) {
        User user = new User();
        user.setId(id);
        user.setStatus(0);
        boolean updated = userService.updateById(user);
        if (!updated) {
            return Result.error(404, "用户不存在");
        }
        return Result.success();
    }
}
