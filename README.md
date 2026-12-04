# 校园二手交易平台（Campus Second-Hand Trading Platform）

SpringBoot 课程实验项目：面向校园场景的二手商品交易系统，覆盖用户注册审核、商品发布与审核、搜索排序、购物车、下单扣费、商家结算、退货退款、评价与后台管理等完整业务闭环。

- 后端：Spring Boot 4.1.2 + MyBatis-Plus + MySQL 8 + JWT
- 前端：Vue 3 + Vite + Element Plus + Pinia + Axios
- 仓库：<https://github.com/niuli498/campus-second-hand>

## 一、功能概览

系统按三种角色划分权限（`USER` 普通用户、`MERCHANT` 商家、`ADMIN` 管理员）。

| 角色 | 主要功能 |
| --- | --- |
| 普通用户 | 手机号注册（图形验证码）、登录、浏览与搜索商品（按价格/销量/上架时间排序）、商品详情、加入购物车、一键下单、钱包充值、订单查询与取消、确认收货、申请退货、商品评价、评价商家 |
| 商家 | 商家入驻申请（上传证件）、发布/下架商品、订单接单与拒绝、确认发货、查看店铺资金与钱包流水、查看买家评价、商家等级与费率展示 |
| 管理员 | 用户审核、商家资质审核、商品上架审核（通过/拒绝）、商家等级设置、平台资金与手续费查看、订单与用户管理、数据看板 |

核心业务链路：`用户下单 → 平台托管扣款 → 商家发货 → 买家确认收货 → 平台结算（扣手续费）→ 卖家入账`，未支付订单 30 分钟超时自动取消，已发货订单 7 天未确认自动确认收货。

## 二、技术栈

| 层次 | 技术选型 | 说明 |
| --- | --- | --- |
| 后端框架 | Spring Boot 4.1.2（Java 21） | 自动配置、内嵌 Tomcat、统一异常处理 |
| 持久层 | MyBatis-Plus 3.5.18 | 单表 CRUD 由 `BaseMapper` 完成，复杂查询用 `LambdaQueryWrapper` |
| 数据库 | MySQL 8（`mysql-connector-j` 9.7） | 库名 `2024011478`，共 15 张表 |
| 认证鉴权 | JJWT（HS256）+ 自定义 `HandlerInterceptor` | 登录签发 24 小时 Token，请求头 `Authorization: Bearer <token>` |
| 密码存储 | Spring Security Crypto（BCrypt） | 数据库中只存哈希值 |
| 缓存 | Caffeine | 图形验证码、热点数据 |
| 参数校验 | `spring-boot-starter-validation` | DTO 上使用 `@NotBlank`、`@Pattern` 等注解 |
| 定时任务 | `@Scheduled`（`OrderService`） | 每 10 秒扫描超时订单 |
| 前端 | Vue 3.5 + Vite 8 | 单页应用，18 个页面组件 |
| UI / 状态 / 请求 | Element Plus、Pinia、Axios | Axios 拦截器统一注入 JWT、统一处理 401 |

## 三、目录结构

```
campus-second-hand
├── src/main/java/com/campus/secondhand
│   ├── CampusSecondHandApplication.java   # 启动类
│   ├── GlobalExceptionHandler.java        # 全局异常处理
│   ├── config/                            # WebConfig（拦截器、静态资源映射）、PasswordConfig
│   ├── interceptor/JwtInterceptor.java    # 登录校验与角色校验
│   ├── controller/                        # 21 个 REST 控制器
│   ├── service/                           # 业务逻辑（订单、资金、商品、用户、评价、退货）
│   ├── mapper/                            # 15 个 MyBatis-Plus Mapper
│   ├── entity/                            # 15 个实体，对应 15 张表
│   ├── dto/                               # 请求/响应对象
│   └── util/                              # JwtUtil、FileUploadUtil
├── src/main/resources
│   ├── application.properties             # 公共配置（不含口令）
│   └── application-local.properties       # 本地口令（已在 .gitignore 中排除）
├── frontend                               # Vue 3 前端工程
│   └── src/{api,views,router,components}
└── pom.xml / mvnw / mvnw.cmd
```

数据库共 15 张表：

`users`、`products`、`product_images`、`cart_items`、`orders`、`order_items`、`wallets`、`wallet_transactions`、`order_funds`、`platform_accounts`、`return_requests`、`product_reviews`、`merchant_reviews`、`merchant_buyer_reviews`、`verification_codes`。

> 建表 SQL 未纳入版本库，请在本地 MySQL 中自行创建 `2024011478` 库并导入实验环境的表结构与初始数据。

## 四、本地运行

环境要求：JDK 21、MySQL 8（服务已启动）、Node.js 18+、npm。

**1. 数据库**

创建数据库 `2024011478`（字符集 `utf8mb4`），端口默认 3306。

**2. 口令配置**

`application.properties` 中通过占位符读取，仓库内不含明文：

```properties
spring.datasource.username=${DB_USER:root}
spring.datasource.password=${DB_PASSWORD:}
```

任选一种方式提供本机口令：

- 方式一：新建 `src/main/resources/application-local.properties`（已被 `.gitignore` 排除），写入 `spring.datasource.password=你的口令`；
- 方式二：在 IDEA 运行配置的 *Environment variables* 中填 `DB_PASSWORD=你的口令`；
- 方式三：命令行启动前设置环境变量 `DB_PASSWORD`。

**3. 启动后端**（默认端口 8081）

```powershell
cd campus-second-hand
.\mvnw.cmd spring-boot:run
```

也可在 IDEA 中直接运行 `CampusSecondHandApplication`。

**4. 启动前端**（默认端口 5173）

```powershell
cd campus-second-hand\frontend
npm install
npm run dev
```

浏览器访问 <http://localhost:5173>。Vite 已配置代理：`/api` 与 `/uploads` 转发到 `http://localhost:8081`。

**5. 上传目录**

商品图片保存到运行目录下的 `uploads/products/`，通过 `/uploads/**` 访问；该目录已加入 `.gitignore`，首次运行会自动创建。

## 五、接口约定

- 统一前缀 `/api`；请求与响应均为 JSON，上传接口为 `multipart/form-data`。
- 登录成功后返回 JWT，前端存 `localStorage`，后续请求自动携带 `Authorization: Bearer <token>`。
- 无需登录的接口：`/api/user/login`、`/api/user/register`、`/api/captcha/**`、`/api/product/on-sale`。
- 拦截器规则：未携带或携带无效 Token 返回 401（提示“请先登录！”）；普通用户访问 `/admin/**` 返回 403（提示“无权限访问！”）。
- 失败响应体包含 `message` 字段，前端拦截器据此弹出提示并做统一处理（401 时清除 Token 并跳转登录页）。

主要控制器：

| 控制器 | 职责 |
| --- | --- |
| `UserController` | 注册、登录、验证码、个人信息 |
| `ProductController` | 发布、上下架、搜索排序、详情 |
| `CartItemController` | 加购、查询、删除、清空 |
| `OrderController` | 下单、查询、取消、确认收货、卖家接单/拒绝 |
| `WalletController` | 余额、充值、流水 |
| `ReturnRequestController` | 退货申请与处理 |
| `ProductReviewController` / `MerchantReviewController` / `MerchantBuyerReviewController` | 商品评价、商家评价、买家评价 |
| `Admin*Controller` | 用户/商家/商品审核、商家等级、平台资金与看板 |

## 六、说明

- 本项目为课程实验作品，代码与数据仅用于教学演示；
- 商家等级与平台费率：1—5 级对应 0.1%、0.2%、0.5%、0.75%、1%，普通用户交易费率为 0；
- 积分规则：消费获得积分，100 积分可抵 1 元，下单时按 100 的整数倍使用。
