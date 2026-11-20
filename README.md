# 校园二手交易平台（market）

基于 Spring Boot + MyBatis + MySQL 的校园二手交易后端，实现了完整的用户认证、商品交易与访问控制链路。

## 技术栈

| 分类 | 技术 |
|---|---|
| 语言 / 运行时 | Java 21 |
| 框架 | Spring Boot 4.0.9、Spring MVC |
| 持久层 | MyBatis 4.0.1（注解式 Mapper） |
| 数据库 | MySQL 8.4 |
| 安全 | BCrypt（spring-security-crypto）、令牌认证（Token） |
| 构建 | Maven |

## 功能

### 商品
- 发布商品（自动绑定当前登录用户为卖家）
- 查询商品列表 / 单个商品
- 修改、删除自己的商品

### 订单
- 下单（事务保证库存与订单一致）
- 查询订单详情（商品、买家、金额三表关联）
- 查询自己的订单列表

### 用户
- 注册（密码 BCrypt 加盐哈希）
- 登录（签发令牌，有效期 2 小时）

## 安全设计

本项目在认证与授权上做了四层处理：

| 机制 | 实现 | 说明 |
|---|---|---|
| 密码哈希 | BCrypt（强度 10） | 每次加盐随机，数据库泄露也无法还原明文 |
| 令牌认证 | `TokenStore` + `LoginInterceptor` | 拦截器统一校验 `Authorization: Bearer <token>` |
| 令牌过期 | 读取时惰性校验 + 定时清理 | 2 小时 TTL；`@Scheduled` 每 10 分钟清扫过期令牌 |
| 水平越权防护 | 归属条件写进 SQL 的 `WHERE` | 查询/修改/删除他人资源时直接「查不到」，返回 404 |

几个关键取舍：

- **归属校验放在 SQL 里，而不是查出来再 `if`**。少写一个判断就全线失守，写进 `WHERE` 则从根本上查不到别人的数据。
- **他人的资源返回 404 而非 403**。403 会暴露「这个 id 存在」，可被用于枚举。
- **身份只从令牌取，绝不信任请求体**。客户端传什么 `buyerId` / `sellerId` 都会被覆盖为令牌中的用户 id。
- **令牌不存在与令牌过期返回同一个结果**（401），避免信息泄露。

## 接口

| 方法 | 路径 | 说明 | 需要令牌 |
|---|---|---|---|
| POST | `/register` | 注册 | 否 |
| POST | `/login` | 登录，返回令牌 | 否 |
| GET | `/products` | 商品列表 | 是 |
| GET | `/products/{id}` | 商品详情 | 是 |
| POST | `/products` | 发布商品 | 是 |
| PUT | `/products/{id}` | 修改自己的商品 | 是 |
| DELETE | `/products/{id}` | 删除自己的商品 | 是 |
| POST | `/orders` | 下单 | 是 |
| GET | `/orders/{id}` | 订单详情 | 是 |
| GET | `/orders` | 我的订单列表 | 是 |

## 快速开始

### 1. 准备数据库

```bash
mysql -u root -p -e "CREATE DATABASE jdbc_learning DEFAULT CHARSET utf8mb4;"
mysql -u root -p jdbc_learning < db/schema.sql
```

`db/schema.sql` 包含建表语句，`db/queries.sql` 是几条常用查询示例。

### 2. 配置连接

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

然后编辑 `application.properties`，填写你自己的数据库账号密码。

### 3. 启动

```bash
mvn spring-boot:run
```

服务监听 `8081` 端口（8080 常被其他程序占用）。

### 4. 试一下

```bash
# 注册
curl -X POST http://localhost:8081/register \
  -H "Content-Type: application/json" \
  -d '{"nickname":"tester","phone":"13900000001","password":"123456"}'

# 登录，拿到令牌
curl -X POST http://localhost:8081/login \
  -H "Content-Type: application/json" \
  -d '{"phone":"13900000001","password":"123456"}'

# 带令牌访问
curl http://localhost:8081/products \
  -H "Authorization: Bearer <把上一步拿到的令牌贴在这>"
```

## 项目结构

```
src/main/java/com/example/market/
├── MarketApplication.java       启动类（含 @EnableScheduling）
├── WebConfig.java               注册拦截器，配置免检路径
├── LoginInterceptor.java        令牌校验
├── TokenStore.java              令牌签发、过期与清理
├── PasswordConfig.java          PasswordEncoder Bean
├── GlobalExceptionHandler.java  统一异常响应
│
├── AuthController.java          注册 / 登录
├── RegisterService(.java/Impl)  注册业务
├── LoginService(.java/Impl)     登录业务
│
├── ProductController.java       商品接口
├── ProductService(.java/Impl)   商品业务
├── ProductMapper.java           商品 SQL
├── Product.java                 商品实体
│
├── OrderController.java         订单接口
├── OrderService(.java/Impl)     订单业务
├── OrderMapper.java             订单 SQL
├── Order.java / OrderDetail.java
│
└── User.java / UserMapper.java
```

## 已知限制

- 令牌保存在内存中，**服务重启后所有用户需重新登录**；多实例部署需改用 Redis。
- 尚无登录失败次数限制（防暴力破解）。
- 手机号以明文存储，生产环境应加密。
- 单元测试与集成测试尚未补齐。
