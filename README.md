# 校园二手交易平台（market）

基于 Spring Boot + MyBatis + MySQL 的校园二手交易后端，实现了完整的用户认证、商品交易与访问控制链路。

## 技术栈

| 分类 | 技术 |
|---|---|
| 语言 / 运行时 | Java 21 |
| 框架 | Spring Boot 4.0.9、Spring MVC |
| 持久层 | MyBatis 4.0.1（注解式 Mapper） |
| 数据库 | MySQL 8.4 |
| 缓存 | Redis（Spring Data Redis / Lettuce） |
| 安全 | BCrypt（spring-security-crypto）、令牌认证（Token） |
| 构建 | Maven |

## 功能

### 商品
- 发布商品（自动绑定当前登录用户为卖家）
- 查询商品列表（分页，`page` / `size` 参数，`size` 上限 100）/ 单个商品
- 上传商品图片（白名单校验扩展名，UUID 重命名，静态访问免登录）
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
| 令牌过期 | Redis 自带 TTL | `set(key, value, 2h)`；应用重启后已签发的令牌仍然有效 |
| 水平越权防护 | 归属条件写进 SQL 的 `WHERE` | 查询/修改/删除他人资源时直接「查不到」，返回 404 |
| 登录限流 | `LoginAttemptService` | 同一手机号连续失败 5 次锁定 15 分钟，返回 429 |

几个关键取舍：

- **归属校验放在 SQL 里，而不是查出来再 `if`**。少写一个判断就全线失守，写进 `WHERE` 则从根本上查不到别人的数据。
- **他人的资源返回 404 而非 403**。403 会暴露「这个 id 存在」，可被用于枚举。
- **身份只从令牌取，绝不信任请求体**。客户端传什么 `buyerId` / `sellerId` 都会被覆盖为令牌中的用户 id。
- **令牌不存在与令牌过期返回同一个结果**（401），避免信息泄露。
- **限流按手机号维度，不按 IP**。挡住的是「反复猜同一个账号的密码」；代价是知道他人手机号的人连错 5 次就能把对方锁 15 分钟，撞库（换手机号逐个试）也挡不住。生产环境应叠加 IP 维度与指数退避。

## 接口

| 方法 | 路径 | 说明 | 需要令牌 |
|---|---|---|---|
| POST | `/register` | 注册 | 否 |
| POST | `/login` | 登录，返回令牌 | 否 |
| GET | `/products` | 商品分页列表（`?page=1&size=10`） | 是 |
| GET | `/products/{id}` | 商品详情 | 是 |
| POST | `/products` | 发布商品 | 是 |
| PUT | `/products/{id}` | 修改自己的商品 | 是 |
| DELETE | `/products/{id}` | 删除自己的商品 | 是 |
| POST | `/upload` | 上传商品图片（multipart，字段 `file`），返回 `{"url":"/uploads/xxx.png"}` | 是 |
| GET | `/uploads/{file}` | 查看已上传的图片 | 否 |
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

然后编辑 `application.properties`，填写你自己的数据库账号密码；本机需先启动 Redis（默认 `127.0.0.1:6379`），并按需修改 `app.upload-dir` 为你的图片存放目录。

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

## 测试

```bash
mvn test
```

现有 33 条测试，分三层：

| 测试类 | 条数 | 层次 | 覆盖内容 | 依赖 |
|---|---|---|---|---|
| `LoginAttemptServiceTest` | 4 | 单元 | 失败计数、第 5 次才锁定、成功清零、按手机号隔离 | 纯内存，无外部依赖 |
| `LoginServiceImplTest` | 4 | 单元 | 密码正确发令牌、密码错误记一次失败、账号不存在、锁定时不查库 | Mockito 替换全部依赖 |
| `AuthControllerTest` | 4 | 接口 | 账号不存在与密码错误返回同一句、`@Valid` 生效、无令牌访问返回 401、注册接口被拦截器放行 | 真实数据库，MockMvc 不进真实端口 |
| `AuthzTest` | 6 | 接口 | 改/删他人商品返回 404 且数据未变、改自己商品成功、查他人订单返回 404、买自己商品被拒 | 真实数据库，`@Transactional` 自动回滚 |
| `OrderTest` | 5 | 接口 | 下单成功且金额/买家取服务端、商品变已售、重复购买 400、商品不存在 400、缺 productId 400、订单列表能看到新单 | 真实数据库，`@Transactional` 自动回滚 |
| `ProductPageTest` | 5 | 接口 | 默认分页参数、两页不重复、`size` 压到上限 100、`page=0` 纠正为 1、超末页返回空列表 | 真实数据库，`@Transactional` 自动回滚 |
| `UploadTest` | 4 | 接口 | 上传 png 成功且静态可访问、`.exe` 被拒、空文件被拒、无令牌 401 | 需要 Redis，上传文件测试后自动删除 |
| `MarketApplicationTests` | 1 | 冒烟 | Spring 上下文能启动 | 真实数据库 + Redis |

`LoginServiceImplTest` 里的两条断言值得单独看：

- `verify(loginAttemptService).recordFailure(PHONE)` —— 保证密码错误时确实记了一次失败。如果 `recordFailure` 被误写到 `throw` 之后，它能立刻抓到。
- `verify(userMapper, never()).findByPhone(any())` —— 保证账号被锁定时连数据库都不查。

## 项目结构

```
src/main/java/com/example/market/
├── MarketApplication.java       启动类（含 @EnableScheduling）
├── WebConfig.java               注册拦截器，配置免检路径
├── LoginInterceptor.java        令牌校验
├── TokenStore.java              令牌签发与过期（Redis）
├── FileController.java          图片上传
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
├── PageResult.java              分页返回结构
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

- 令牌保存在单机 Redis 中，应用重启不掉线；但 Redis 本身重启（且未做持久化）会丢失。
- 登录失败次数保存在内存中，**服务重启后计数归零**；多实例部署同样需改用 Redis。
- 图片存本地磁盘，多实例部署需换对象存储（如 OSS）。
- 手机号以明文存储，生产环境应加密。
- 商品增删改仍靠手工验证，尚未补接口测试。
