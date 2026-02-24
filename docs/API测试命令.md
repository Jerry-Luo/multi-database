# API 测试 cURL 命令

> 假设应用运行在 `http://localhost:8080`

## 1. 系统信息

### 健康检查
```bash
curl -X GET http://localhost:8080/api/system/health
```

### 查看数据库信息
```bash
curl -X GET http://localhost:8080/api/system/database
```

---

## 2. 用户 CRUD 操作

### 创建用户
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{
    "name": "张三",
    "email": "zhangsan@example.com",
    "status": 1,
    "extra": "{\"level\": \"vip\", \"score\": 100}"
  }'
```

### 查询单个用户
```bash
curl -X GET http://localhost:8080/api/users/1
```

### 更新用户
```bash
curl -X PUT http://localhost:8080/api/users/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "张三（已更新）",
    "email": "zhangsan_new@example.com",
    "status": 1
  }'
```

### 删除用户（逻辑删除）
```bash
curl -X DELETE http://localhost:8080/api/users/1
```

---

## 3. 列表与分页查询

### 分页查询（默认第1页，每页10条）
```bash
curl -X GET "http://localhost:8080/api/users"
```

### 分页查询（带参数）
```bash
curl -X GET "http://localhost:8080/api/users?pageNum=1&pageSize=5&status=1"
```

### 按名称模糊查询
```bash
curl -X GET "http://localhost:8080/api/users?name=张"
```

### 查询所有启用的用户
```bash
curl -X GET http://localhost:8080/api/users/active
```

---

## 4. 批量操作

### 批量创建/更新（Upsert）
```bash
curl -X POST http://localhost:8080/api/users/batch \
  -H "Content-Type: application/json" \
  -d '[
    {
      "id": 100,
      "name": "批量用户1",
      "email": "batch1@example.com",
      "status": 1,
      "extra": "{\"level\": \"normal\"}"
    },
    {
      "id": 101,
      "name": "批量用户2",
      "email": "batch2@example.com",
      "status": 1,
      "extra": "{\"level\": \"normal\"}"
    },
    {
      "id": 102,
      "name": "批量用户3",
      "email": "batch3@example.com",
      "status": 0,
      "extra": "{\"level\": \"normal\"}"
    }
  ]'
```

### 批量删除
```bash
curl -X DELETE "http://localhost:8080/api/users/batch?ids=100,101,102"
```

---

## 5. 特殊查询

### 根据 JSON 字段查询（查找 VIP 用户）
```bash
curl -X GET "http://localhost:8080/api/users/by-extra?key=level&value=vip"
```

### 统计活跃用户数
```bash
curl -X GET "http://localhost:8080/api/users/count/active?minId=0"
```

---

## 6. 状态操作

### 启用用户
```bash
curl -X PATCH http://localhost:8080/api/users/1/enable
```

### 禁用用户
```bash
curl -X PATCH http://localhost:8080/api/users/1/disable
```

---

## 7. 参数校验测试

### 测试空用户名（应返回 400 错误）
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{
    "name": "",
    "email": "test@example.com"
  }'
```

### 测试无效邮箱格式（应返回 400 错误）
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{
    "name": "测试用户",
    "email": "invalid-email"
  }'
```

### 测试用户名过短（应返回 400 错误）
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{
    "name": "A",
    "email": "test@example.com"
  }'
```

---

## 8. 完整测试脚本

```bash
#!/bin/bash
# API 测试脚本

BASE_URL="http://localhost:8080"

echo "=== 1. 健康检查 ==="
curl -s $BASE_URL/api/system/health | jq

echo -e "\n=== 2. 数据库信息 ==="
curl -s $BASE_URL/api/system/database | jq

echo -e "\n=== 3. 创建用户 ==="
curl -s -X POST $BASE_URL/api/users \
  -H "Content-Type: application/json" \
  -d '{"name": "测试用户", "email": "test@example.com", "status": 1}' | jq

echo -e "\n=== 4. 查询用户列表 ==="
curl -s "$BASE_URL/api/users?pageNum=1&pageSize=5" | jq

echo -e "\n=== 5. 查询单个用户 ==="
curl -s $BASE_URL/api/users/1 | jq

echo -e "\n=== 6. 更新用户 ==="
curl -s -X PUT $BASE_URL/api/users/1 \
  -H "Content-Type: application/json" \
  -d '{"name": "更新后的用户"}' | jq

echo -e "\n=== 7. 启用用户 ==="
curl -s -X PATCH $BASE_URL/api/users/1/enable | jq

echo -e "\n=== 8. 查询活跃用户 ==="
curl -s $BASE_URL/api/users/active | jq

echo -e "\n=== 测试完成 ==="
```

---

## 使用 HTTPie（可选）

如果安装了 HTTPie，可以使用更简洁的语法：

```bash
# 健康检查
http GET :8080/api/system/health

# 创建用户
http POST :8080/api/users name="张三" email="zhangsan@example.com" status:=1

# 分页查询
http GET :8080/api/users pageNum==1 pageSize==10 status==1

# 更新用户
http PUT :8080/api/users/1 name="张三（已更新）"

# 删除用户
http DELETE :8080/api/users/1
```
