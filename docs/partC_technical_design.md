# Part C 技术设计文档：实现与仓库

> 课程：DSC5003 Storing and Retrieving Data · Group Project (Track 1)
> 项目：Online Food Delivery System（参考 Meituan Waimai / HungryPanda）
> 分工：C — 实现与仓库（接口 · 前端 · 并发扣库存与事务隔离 · README 一键启动 · 仓库创建 · 报告第 4 节 1.5 页）
> 版本：v1.1 · 2026-12-02（v1.1 把原 `README.md` 里 Part C 技术文档的可取之处并入本文，清单见第 0 节"合并记录"）
> 上游输入：`docs/partA_design_and_indexing.md`、`sql/01_schema.sql`、`sql/02_views_and_queries.sql`、`sql/03_seed_small.sql`、`DATABASE_CONNECTION_GUIDE.md`
> 状态：**M0–M3 已实现并验收（2026-12-02）**。M1 的三策略压测矩阵、11.2 并发正确性用例、Q12/Q14 EXPLAIN、地址与管理端 CRUD、SSE 看板均已实测；M2 的骨架屏/空态、防抖搜索、乐观更新、状态时间线、ECharts、ESLint/Prettier/Vitest、路由分包与跟随系统暗色均已实测；M3 的五档断点、顾客端三形态（手机 Tab / 平板双栏+购物车抽屉 / 桌面三栏）、管理端三形态（手机抽屉 / 平板 64px 图标栏 / 桌面 220px 侧栏）与 375–1920px 设备矩阵均已实测，结果见 `README.md` 与 `results/stress_summary.csv`。本文其余目录、命令和接口均为验收契约。

---

## 0. 文档说明

**给谁看**：C 按本文件实现；A/B 把 5.5、5.6 节当接口契约；D 直接取第 14 节的交付物和 `docs/report_section4_implementation_en.md`。

**已锁定决策**（头脑风暴结论，不再反复）：

| 决策项 | 结论 | 备注 |
| :--- | :--- | :--- |
| 后端 | Java 21 + Spring Boot 3.5.x + MyBatis | 团队指定 Java |
| 前端 | Vue 3 + Vite，管理端用 Element Plus | |
| 扣库存 | 三模式可切换 + 压测脚本 | naive / atomic / pessimistic |
| 顾客登录 | 开发态模拟登录 + JWT | 生产替换点见 5.4 |
| JDK / Git | winget 安装 Temurin 21 / Git | 本机均未安装 |
| 远端仓库 | GitHub | 推送需本人登录授权 |
| 报告第 4 节 | 系统实现全景，英文初稿，约 1.5 页 | 标题以 D 的骨架为准 |

**待你确认**（不影响开工，已给默认值）：

| 事项 | 默认 | 备选 |
| :--- | :--- | :--- |
| 界面语言 | 英文（与种子数据、报告一致） | 中文 / 中英切换（M2 加 vue-i18n） |
| 套餐库存语义 | 只扣被售出 SKU（dish 或 setmeal）的库存 | 同时扣组成菜品库存（M1 可选，用于死锁演示） |
| 前端语言 | JavaScript + JSDoc 类型注释 | TypeScript |

**合并记录**（v1.1，与原 `README.md` 中 Part C 技术文档的关系）：

两份文档都自称"已确认"，但在持久层（MyBatis vs Spring JDBC）、认证（JWT vs 会话）、前端语言、部署（本机脚本 vs Docker）、套餐库存语义、支付流程上结论相反。v1.1 起**以本文为准**，对方写得更好的部分已并入：

| 并入的内容 | 并入位置 |
| :--- | :--- |
| "方案已确认、代码未实现、不得把计划写成结果"的状态声明 | 本文头部 |
| 防重复下单：结算先锁用户行，`Idempotency-Key` 让超时重发返回首次结果 | 5.5、5.8.3、9.3 |
| 库存不足时返回具体哪些商品不足；响应带 `X-Request-Id` | 5.3 |
| 锁顺序总规则：user → dish → setmeal，所有写路径遵守 | 5.8.5 |
| 取消 / 拒单只回补一次库存 | 5.8.6 |
| 套餐组成不可变，才能按组成回补 | 5.8.7 |
| 数据库初始化的数据安全规则：只对空库初始化，重置需显式确认 | 8.2 |
| 并发正确性测试矩阵、四条不变量、完成定义 | 11.2、11.3 |

未采纳：Docker Compose / Nginx / Testcontainers（本机无 Docker，见 1.4）；字符串错误码（沿用数字码，前端与附录 A 不动，只加 `details`）；运行账号与初始化账号分离（本机单人开发，收益小）。

---

## 1. 范围与边界

### 1.1 项目要求

《TeamForming.pdf》仅 1 页组队表，对项目的定义是：

> Track 1：以 Meituan Waimai / HungryPanda 为参考，设计并实现一个 MySQL 关系型数据库，支撑**商家管理后台**和**顾客点餐应用**两侧；覆盖完整数据库开发生命周期；11 张核心表；交付 ER 图、SQL 脚本、样例数据、查询/视图脚本。

没有更细的评分细则，C 的范围以小组分工计划为准。

### 1.2 C 的交付物

| # | 交付物 | 验收标准 | 产出位置 |
| :-: | :--- | :--- | :--- |
| 1 | 接口 | 端点覆盖 Q1–Q15b；Swagger UI 可访问 | `backend/` |
| 2 | 前端 | 顾客端可完整下单；管理端可接单、管理、看统计 | `frontend/` |
| 3 | 并发扣库存（事务隔离） | 三模式可切换；压测有对照表 | `backend/.../checkout`、`stress` profile |
| 4 | README 一键启动 | 新机器按 README 三条命令内跑起来 | `README.md`、`start.bat`、`start.sh` |
| 5 | 仓库创建 | git init，远端可访问，`.gitignore` 正确 | GitHub |
| 6 | 报告第 4 节 1.5 页 | 英文初稿，图/表齐全 | `docs/report_section4_implementation_en.md` |

### 1.3 与 A / B / D 的接口边界

| 对方 | 我依赖他们什么 | 他们依赖我什么 | 约束 |
| :--- | :--- | :--- | :--- |
| A（设计与索引） | `sql/01~03`、索引清单、`CHECK (stock >= 0)` 钩子 | 运行时实际使用的查询与执行计划，可回填索引论证 | **C 不改 `sql/`**；需改表（如加 `version` 列）→ 提给 A 决定 |
| B（数据与实验） | 数据生成器（1k → 10k → 100k → 500k） | 分页/统计端点直接作为 B 的实验入口；压测表格式与 B 的三组对照对齐 | 一键启动的 `--scale` 参数调用 B 的脚本，C 不维护生成器 |
| D（主编与提交） | 报告骨架（第 4 节标题/页数） | 本技术文档、第 4 节英文初稿、架构图、压测表 | 交付时间点见第 14 节 |

### 1.4 不做的事

- 真实微信登录 / 支付（用模拟登录、模拟支付替代，保留替换点）
- Redis 分布式锁、消息队列、微服务（课程重点是 MySQL 本身）
- Docker（本机无 Docker，MySQL 已有便携版）
- 多商户 / 多店铺（schema 是单店模型）

---

## 2. 技术选型

### 2.1 结论

| 层 | 选型 | 为什么 | 被否方案与否决原因 |
| :--- | :--- | :--- | :--- |
| 语言 / 运行时 | Java 21 LTS | 团队指定；虚拟线程可用于压测客户端 | Python / Node：团队不选 |
| 框架 | Spring Boot 3.5.x | 生态最成熟；MyBatis / springdoc 有官方适配线 | 4.2：2026-11 刚发布，MyBatis / springdoc 适配与教程少 |
| 持久层 | MyBatis（注解 SQL 为主） | SQL 全部可见，mapper 方法与 Q1–Q15b 一一对应，利于展示索引绑定 | JPA 隐藏 SQL；JdbcTemplate 手写 RowMapper 啰嗦 |
| 连接池 / 驱动 | HikariCP（Boot 默认）+ mysql-connector-j（Boot BOM 管版本） | 零配置 | — |
| API 文档 | springdoc-openapi 2.8.x（Swagger UI） | 自动生成，"接口"交付物直接拿到 | 手写 OpenAPI 易漂移 |
| 认证 | jjwt + Spring 拦截器 | 两类角色、代码透明、与苍穹外卖同源 | Spring Security 配置重 |
| 事务 | `TransactionTemplate`（编程式） | 运行时切换隔离级别和策略，适合对照实验 | 纯注解 `@Transactional` 的隔离级别是静态的 |
| 前端框架 | Vue 3.5 + Vite 8 + Vue Router 5 + Pinia 4 | 团队指定；Vite 开发体验好 | React：团队不选 |
| 管理端 UI | Element Plus 2.14 | 表格 / 表单 / 弹窗齐全，桌面后台最省事 | 自写表格成本高 |
| 顾客端 UI | 自写组件 + CSS 变量 | 点餐页结构特殊，自写更可控、更轻 | Vant 可用但定制空间小 |
| HTTP | Axios 1.x | 拦截器统一带 token、统一错误处理 | — |
| 构建 | Maven Wrapper（`mvnw.cmd`） | 评审 / 队友不用装 Maven | 全局 Maven |
| 数据库 | MySQL 8.4.9（已有） | Part A 目标 | — |

### 2.2 版本基线

实现时用 `mvnw` / `npm view` 锁定到具体补丁号，先按下表：

| 组件 | 版本线 | 说明 |
| :--- | :--- | :--- |
| JDK | Temurin 21 (LTS) | `winget install EclipseAdoptium.Temurin.21.JDK` |
| Spring Boot | 3.5.16 | 3.x 最后一个 OSS 版本（2026-06）；MyBatis starter 3.0.x / springdoc 2.8.x 适配线 |
| mybatis-spring-boot-starter | 3.0.x | 当前 3.0.5（2025-07） |
| springdoc-openapi-starter-webmvc-ui | 2.8.x | 当前 2.8.17（2026-04）；3.x 对应 Boot 4 |
| jjwt | 0.12.x | 实现时锁最新 |
| Node.js | 22（本机 22.22.2） | 当前 Vue 工具链的实际下限 |
| vue / vue-router / pinia | 3.5.x / 5.x / 4.x | 2026-10 快照：3.5.44 / 5.4.0 / 4.1.0 |
| vite | 8.x | Rolldown 打包器 |
| element-plus | 2.14.x | |
| axios | 1.x | |
| MySQL | 8.4.9 | 便携版，`127.0.0.1:3306` |

> 注意：Vue Router 已到 5.x、Pinia 已到 4.x，与旧教程（Router 4 / Pinia 2）有差异，实现时以官方文档为准。
> 若课程要求用最新 Spring Boot 4.2，需先验证 MyBatis / springdoc 的 Boot 4 适配版本，再统一升级；不在本版范围。

### 2.3 本机前置条件（实现前一次性完成）

| 步骤 | 命令 / 操作 | 备注 |
| :--- | :--- | :--- |
| 装 JDK | `winget install EclipseAdoptium.Temurin.21.JDK` | MSI 可能弹 UAC；装完重开终端 |
| 装 Git | `winget install Git.Git` | 装完重开终端 |
| MySQL | `C:\Users\yingc\mysql\start-mysql.bat` | 未注册服务，重启后要手动启动 |
| npm | 用 `npm.cmd`，不用 `npm` | `npm.ps1` 被执行策略拦截 |
| 配置 | 复制 `.env.example` → `.env`，填 `DB_PASSWORD` | `.env` 不入库 |

---

## 3. 总体架构

```mermaid
flowchart LR
  subgraph Browser["浏览器 · 多设备"]
    U["顾客端 SPA<br/>移动优先 · 响应式"]
    A["管理端 SPA<br/>桌面优先 · 平板适配"]
  end
  subgraph BE["backend · Spring Boot 3.5 (Java 21)"]
    JWT["JWT 拦截器"]
    CTL["Controller<br/>/api/user/** · /api/admin/**"]
    SVC["Service<br/>订单状态机 · 结算事务 · 定价"]
    STK["checkout.StockStrategy<br/>naive · atomic · pessimistic"]
    MAP["Mapper (MyBatis 注解 SQL)<br/>端点 ↔ Q1–Q15b ↔ 索引"]
    DOC["springdoc Swagger UI"]
  end
  DB[("MySQL 8.4<br/>food_delivery_db<br/>InnoDB · 默认 REPEATABLE READ")]
  U & A -->|"HTTP JSON + Bearer JWT"| JWT --> CTL --> SVC
  SVC --> STK --> MAP --> DB
  DOC -.自动生成.-> CTL
```

**设计原则**（贯穿后端所有代码）：

1. **SQL 可见且绑定索引**：每个端点背后就是 A 的一条查询，不在代码里"随手写"新 SQL。
2. **钱和库存只在后端算**：前端不传价格，结算时以目录价为准生成快照。
3. **状态变更用条件更新**：`UPDATE ... WHERE id = ? AND status = ?`，靠 affected rows 判断，天然幂等。
4. **不做 ORM 魔法**：不用 `updateById` 回写整行（这正是 naive 策略复现的错误模式）。
5. **约束是最后防线**：`CHECK (stock >= 0)` 只能拦住非法值，拦不住并发丢失更新，应用层必须自己正确。

---

## 4. 仓库结构

### 4.1 目录与所有权

```text
food-delivery-system/                  ← 仓库根（git init 在这里）
├── README.md                          ← C：一键启动、架构、端点表、实验说明
├── start.bat / start.sh / stop.bat    ← C：一键启动
├── .env.example / .gitignore / .gitattributes
├── backend/                           ← C
│   ├── pom.xml  mvnw  mvnw.cmd  .mvn/
│   ├── src/main/java/com/dsc5003/fooddelivery/
│   │   ├── config/        配置：MyBatis、Web、OpenAPI、Jackson
│   │   ├── common/        Result、PageResult、ErrorCode、BusinessException、GlobalExceptionHandler
│   │   ├── auth/          JwtService、JwtInterceptor、LoginContext
│   │   ├── controller/user/     顾客端
│   │   ├── controller/admin/    管理端
│   │   ├── service/       业务接口 + impl
│   │   ├── checkout/      扣库存策略（5.8）
│   │   ├── mapper/        MyBatis 注解 mapper
│   │   ├── model/         po（表）/ dto（请求）/ vo（响应）
│   │   └── stress/        压测工具（stress profile）
│   └── src/main/resources/
│       ├── application.yml / application-dev.yml / application-stress.yml
│       └── static/        prod 模式放前端构建产物（gitignore）
├── frontend/                          ← C
│   ├── package.json  vite.config.js  index.html
│   └── src/{api, router, stores, views/user, views/admin, components, styles, composables}
├── sql/                               ← A：唯一事实源，C 不改
├── figures/                           ← A/B
├── scripts/                           ← A 的 validate_partA.py；B 的生成器
├── results/                           ← 压测输出（大文件 gitignore）
├── data/                              ← B：生成的大数据集（gitignore）
└── docs/
    ├── partA_design_and_indexing.md
    ├── partC_technical_design.md           ← 本文
    └── report_section4_implementation_en.md
```

### 4.2 Git 规范

| 项 | 约定 |
| :--- | :--- |
| 初始化 | `git init -b main`，在 `food-delivery-system/` 执行 |
| `.gitignore` | `node_modules/`、`target/`、`.env`、`.db-initialized`、`backend/src/main/resources/static/`、`results/*.csv`、`data/`、`*.log`、`.idea/`、`*.rar` |
| `.gitattributes` | `* text=auto eol=lf`，`*.bat eol=crlf`，`*.png/*.jpg -text` |
| 提交信息 | Conventional Commits：`feat(checkout): …`、`fix(cart): …`、`docs(readme): …` |
| 分支 | `main` 可运行；功能分支 `feat/<topic>` 合回 `main` |
| 目录所有权 | A：`sql/`、`figures/`；B：`scripts/`、`data/`、`results/`；C：`backend/`、`frontend/`、根脚本、`README.md`；D：`report/` |
| 远端 | GitHub，本人创建空仓库后 `git remote add origin <url>` 并推送 |

> `sql/` 目录下现有的 `food-delivery-system-part A.rar` 不入库，放在仓库外或加入 `.gitignore`。

---

## 5. 后端设计

### 5.1 工程与依赖

`pom.xml` 关键依赖：

| 依赖 | 用途 |
| :--- | :--- |
| `spring-boot-starter-web` | REST |
| `spring-boot-starter-validation` | 请求参数校验 |
| `org.mybatis.spring.boot:mybatis-spring-boot-starter:3.0.x` | 持久层（自带 HikariCP、`TransactionTemplate`） |
| `com.mysql:mysql-connector-j`（runtime，版本交给 Boot BOM） | JDBC 驱动 |
| `org.springdoc:springdoc-openapi-starter-webmvc-ui:2.8.x` | Swagger UI |
| `io.jsonwebtoken:jjwt-api` + `jjwt-impl` + `jjwt-jackson`（runtime） | JWT |
| `spring-boot-starter-actuator` | `/actuator/health`，供启动脚本探活 |
| `spring-boot-starter-test`（test） | 测试 |

MyBatis 配置：`mybatis.configuration.map-underscore-to-camel-case=true`，`@MapperScan("com.dsc5003.fooddelivery.mapper")`，插入用 `@Options(useGeneratedKeys = true, keyProperty = "id")` 取回自增主键。

### 5.2 配置与多环境

`application.yml` 全部用环境变量占位，**不写死密码**：

```yaml
spring:
  config.import: optional:file:.env[.properties]
  datasource:
    url: jdbc:mysql://${DB_HOST:127.0.0.1}:${DB_PORT:3306}/${DB_NAME:food_delivery_db}?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: ${DB_USER:root}
    password: ${DB_PASSWORD:}
    hikari:
      maximum-pool-size: ${DB_POOL_SIZE:20}
      connection-timeout: 5000
server:
  port: ${SERVER_PORT:8080}
app:
  jwt-secret: ${JWT_SECRET:}
  checkout:
    strategy: ${CHECKOUT_STRATEGY:atomic}          # naive | atomic | pessimistic
    isolation: ${CHECKOUT_ISOLATION:DEFAULT}        # DEFAULT | READ_COMMITTED | REPEATABLE_READ
  experiments:
    enabled: ${EXPERIMENTS_ENABLED:false}          # 为 true 时允许请求头切策略，仅实验用
```

| Profile | 用途 |
| :--- | :--- |
| 默认 | 生产式：只读 `.env`，策略固定为 atomic |
| `dev` | 打开 SQL 日志（`logging.level.*.mapper=DEBUG`），实验头可用 |
| `stress` | `web-application-type=none`，只跑压测 `CommandLineRunner`，跑完退出；压测时它是第二个进程，见 5.8.9 |
| `dbinit` | 按 `01 → 03 → 02` 顺序初始化数据库；非空库拒绝执行，规则见 8.2 |

除 `dbinit` 外，其余 profile 启动时都会先校验表结构（12 张表齐全才继续，缺表即退出），处理规则见 8.2。

### 5.3 统一响应与异常

响应包裹：`{ "code": 0, "message": "ok", "data": ... }`。分页：OFFSET 模式 `{ records, total, page, size }`；键集模式 `{ records, nextCursor, hasMore }`。

| 错误码 | HTTP | 含义 |
| :--- | :-: | :--- |
| 0 | 200 | 成功 |
| 40000 | 400 | 参数错误 |
| 40100 / 40101 | 401 | 未登录 / token 过期 |
| 40300 | 403 | 无权限 / 账号禁用 |
| 40400 | 404 | 资源不存在 |
| 40900 | 409 | 非法状态流转（如已完成再取消） |
| 40901 | 409 | 唯一键冲突（名称已存在 / 幂等键已被其他顾客的订单使用） |
| 42200 / 42201 / 42202 | 422 | 购物车为空 / 库存不足 / 商品已下架 |
| 50301 | 503 | 死锁或锁等待超时，请重试 |

MySQL 错误码映射（`GlobalExceptionHandler`）：`3819` CHECK 违反 → 42201；`1213` 死锁、`1205` 锁等待超时 → 50301；`1062` 唯一键冲突 → 40901。

错误响应的 `data` 带 `details`，让前端能直接说清楚"错在哪"：

| 错误码 | `data.details` 内容 |
| :--- | :--- |
| 42201 | `[{ type, id, name, requested, stock }]`：哪些商品不足、要了几份、当前还剩几份 |
| 42202 | `[{ type, id, name }]`：哪些商品已下架 |
| 40900 | `{ currentStatus }`：订单当前状态，前端据此刷新 |

所有响应带 `X-Request-Id` 头（过滤器生成 UUID 并写入日志 MDC）。排查并发问题时，拿响应里的这个 id 就能在日志中找到对应请求；压测的失败明细也按它对账。

> 读 `stock` 填 `details` 时要用 `FOR UPDATE`（当前读）。RR 下普通 `SELECT` 是快照读，拿到的可能是本事务开始时的旧值。

### 5.4 认证与授权

| 角色 | 登录方式 | 查询 | JWT claims | 拦截规则 |
| :--- | :--- | :--- | :--- | :--- |
| 顾客 `USER` | `POST /api/user/login`，body 为 `{ userId }` 或 `{ phone }` | 主键或 `idx_user_phone`（Q7） | `uid`、`role` | `/api/user/**` 需 `USER` |
| 员工 `ADMIN` | `POST /api/admin/employee/login`，用户名 + 密码 | `uk_employee_username` | `uid`、`role`、`username` | `/api/admin/**` 需 `ADMIN` |

- JWT：HS256，密钥来自 `JWT_SECRET`，开发期 TTL 7 天；`JwtInterceptor` 校验后把 `uid/role` 放入 `LoginContext`（ThreadLocal）。
- 排除路径：登录接口、`/v3/api-docs/**`、`/swagger-ui/**`、`/actuator/health`。
- **顾客登录的生产替换点**：`UserAuthService.login(WechatCode)` 内部用 `openid` 查 `uk_user_openid`；开发态只是把"code2session 换 openid"换成直接按 id/phone 查，接口不变。
- **员工密码**：种子数据是 MD5（`03_seed_small.sql` 中两名员工都是 `e10adc39…` = `123456`）。M0 用 MD5 比对保证零改动可登录；M1 改为"登录成功后透明升级 BCrypt"（已核对 `01_schema.sql`：`employee.password` 为 `VARCHAR(64)`，BCrypt 密文 60 字符可直接存），新建员工直接 BCrypt。文档中注明 MD5 仅兼容种子数据。
- 员工 `status = 0` 时返回 40300 并提示账号禁用。

### 5.5 接口清单

前缀：顾客端 `/api/user`，管理端 `/api/admin`。阶段列：M0 最小实现 / M1 高级 / M2 完善。

**顾客端**

| 方法 | 路径 | 对应查询 | 绑定索引 / 说明 | 阶段 |
| :--- | :--- | :-: | :--- | :-: |
| GET | `/menu` | 视图 `v_active_menu` | 一次拉全量在售菜品 + 分类，展示逻辑数据独立性 | M0 |
| GET | `/category` | Q1 | `idx_category_type_status_sort` | M0 |
| GET | `/dish?categoryId=` | Q2 | `idx_dish_cat_status_sort` | M0 |
| GET | `/dish/{id}/flavors` | Q4 | `uk_dish_flavor_dish_name` 左前缀 | M0 |
| GET | `/setmeal?categoryId=` | Q5 | `idx_setmeal_cat_status` | M0 |
| GET | `/setmeal/{id}` | 套餐明细 | `uk_setmeal_dish_pair` 左前缀 | M0 |
| GET | `/search?keyword=` | Q3 | `uk_dish_name` 前缀 `LIKE 'kw%'` | M1 |
| GET / POST / PUT / DELETE | `/address` | Q8 | `idx_address_user_default`；设默认地址用事务保证每人只有一条默认 | M0（增删改 M1） |
| GET | `/address/default` | Q8 | 同上 | M0 |
| GET | `/cart` | Q9 | `idx_cart_user_dish_setmeal` 左前缀 | M0 |
| POST | `/cart` | Q9 | 事务内先锁用户行，再查是否已有同款（含口味）→ 有则 `number + n`，无则插入 | M0 |
| PUT / DELETE | `/cart/{id}`、`/cart` | — | 改数量 / 清空 | M0 |
| POST | `/checkout` | — | 结算事务，见 5.8；请求头 `Idempotency-Key`（UUID）防止重复下单 | M0 |
| POST | `/orders/{id}/pay` | — | 模拟支付：`status 1→2`，`pay_status=1`，写 `checkout_time` | M0 |
| GET | `/orders?mode=offset&page=&size=` | Q10a | `idx_orders_user_time_id`，`LIMIT … OFFSET …` | M0 |
| GET | `/orders?mode=keyset&cursor=&size=` | Q10b | 键集分页，见第 6 节 | M1 |
| GET | `/orders/{id}` | Q13 | `idx_order_detail_order` | M0 |
| GET | `/orders/stats` | Q12 | 覆盖索引 `idx_orders_user_status_amt` | M1 |
| POST | `/orders/{id}/cancel` | — | 顾客取消，仅 `status IN (1,2)`，回补库存 | M0 |
| GET | `/me` | — | 当前用户 | M0 |

**管理端**

| 方法 | 路径 | 对应查询 | 绑定索引 / 说明 | 阶段 |
| :--- | :--- | :-: | :--- | :-: |
| POST | `/employee/login` | — | 见 5.4 | M0 |
| GET | `/orders?status=&from=&to=&cursor=&size=` | Q11 | `idx_orders_status_time`，按 `(order_time, id)` 升序键集 | M0 |
| GET | `/orders/{id}` | Q13 | 走视图 `v_order_summary` | M0 |
| POST | `/orders/{id}/accept` | — | `status 2→3` | M0 |
| POST | `/orders/{id}/reject` | — | `status 2→6`，写 `rejection_reason`，回补库存、退款 | M0 |
| POST | `/orders/{id}/deliver` | — | `status 3→4` | M0 |
| POST | `/orders/{id}/complete` | — | `status 4→5` | M0 |
| POST | `/orders/{id}/cancel` | — | 管理端取消 `1–3 → 6`，回补库存（配送中不可取消，与 5.7 一致） | M1 |
| GET / POST / PUT / DELETE | `/dish`、`/setmeal`、`/category` | Q3 | 搜索 `uk_dish_name`；下架 / 删除前先跑 Q6 | M1 |
| GET / POST / PUT / DELETE | `/employee` | — | 员工管理 | M1 |
| GET | `/users?phone=` | Q7 | `idx_user_phone` | M1 |
| GET | `/sales/dish/{id}` | Q14 | 覆盖索引 `idx_order_detail_dish_cov` | M1 |
| GET | `/sales/daily?source=live\|preagg&explain=` | Q15a / Q15b | 可切换；`explain=true` 返回 `EXPLAIN` 计划 | M1 |
| POST | `/sales/refresh` | ETL | 原样执行 `02` 文件 Part 3 的 upsert | M0 |
| POST | `/stats/dashboard` | Q11 + Q15b | 今日订单数、营业额、待接单数 | M0 |

### 5.6 数据访问层

约定：

1. 一个 mapper 方法对应 A 的一条查询，方法名带查询编号注释，例如 `selectOrderPageOffset /* Q10a */`。
2. 简单 SQL 用 `@Select/@Update` 注解；动态条件（批量插入、多条件筛选）用 `<script>` 或 XML。
3. 只投影需要的列，配合覆盖索引（Q12、Q14）实现 Index-Only Scan；响应 VO 不输出 `employee.password`、`user.openid`、`user.id_number` 等敏感列。
4. 所有写操作走显式 `UPDATE ... SET col = 表达式`，不用 `updateById` 整行回写。
5. 金额 `DECIMAL` ↔ `BigDecimal`，时间 `DATETIME` ↔ `LocalDateTime`。
6. 参数一律 `#{}` 绑定；`ORDER BY` 的排序列走服务端白名单映射，不用 `${}` 拼接任何用户输入。

关键 mapper 与索引对照：

| Mapper 方法 | SQL 要点 | 绑定索引 |
| :--- | :--- | :--- |
| `DishMapper.selectOnSaleByCategory` (Q2) | `WHERE category_id=? AND status=1 ORDER BY sort` | `idx_dish_cat_status_sort` |
| `OrderMapper.selectPageOffset` (Q10a) | `WHERE user_id=? ORDER BY order_time DESC, id DESC LIMIT ? OFFSET ?` | `idx_orders_user_time_id` |
| `OrderMapper.selectPageKeyset` (Q10b) | 见第 6 节 | `idx_orders_user_time_id` |
| `OrderMapper.selectBoard` (Q11) | `WHERE status=? AND order_time>=? ORDER BY order_time, id` | `idx_orders_status_time` |
| `OrderMapper.selectUserStats` (Q12) | `COUNT(*), SUM(amount) WHERE user_id=? AND status=5` | `idx_orders_user_status_amt`（覆盖） |
| `OrderDetailMapper.selectByOrder` (Q13) | `WHERE order_id=?` | `idx_order_detail_order` |
| `OrderDetailMapper.selectDishSales` (Q14) | `SUM(number), SUM(number*amount) WHERE dish_id=?` | `idx_order_detail_dish_cov`（覆盖） |
| `SalesMapper.selectDailyLive` (Q15a) | 三表 JOIN，原样取自 `02` | `idx_orders_status_time` + `idx_order_detail_order` |
| `SalesMapper.selectDailyPreagg` (Q15b) | 查 `daily_sales_summary` | `idx_daily_sales_date_cat_rev` |
| `SalesMapper.refreshSummary` (ETL) | `INSERT … ON DUPLICATE KEY UPDATE`，原样取自 `02` | `uk_daily_sales_date_dish` |

`dev` profile 下 MyBatis 日志会打印完整 SQL，演示时可以直接把端点、SQL、`EXPLAIN` 三者对上。

### 5.7 订单状态机

```mermaid
stateDiagram-v2
  [*] --> Pending: checkout（扣库存）
  Pending --> ToAccept: 顾客支付（模拟）
  Pending --> Cancelled: 顾客取消（回补库存）
  ToAccept --> Accepted: 商家接单
  ToAccept --> Cancelled: 商家拒单 / 顾客取消（回补库存、退款）
  Accepted --> Delivering: 商家出餐
  Accepted --> Cancelled: 商家取消（回补库存、退款）
  Delivering --> Completed: 送达
  Completed --> [*]
  Cancelled --> [*]
```

`orders.status`（与 `01_schema.sql` 的列注释一致）：1 Pending、2 ToAccept、3 Accepted、4 Delivering、5 Completed、6 Cancelled。`pay_status`：0 未付、1 已付、2 已退款。

谁能从哪个状态取消：顾客 1、2 → 6；商家拒单 2 → 6；管理端取消 1–3 → 6。**进入 Delivering（4）后不再允许取消。**接口清单（5.5）与回补逻辑（5.8.6）都以本图为准。

**条件更新模式**（所有状态变更统一用法，幂等且免并发 bug）：

```sql
UPDATE orders SET status = #{to}, update_time = NOW()
WHERE id = #{id} AND status = #{expected};
-- affected rows = 1 才算成功；= 0 说明已被别人改过，返回 40900
```

### 5.8 并发扣库存与事务隔离（核心）

#### 5.8.1 问题

高并发结账时，"先查库存、再判断、再写回"三步不是原子的：

- **丢失更新**：两个事务都读到 `stock = 10`，都判断够，都写回 9 → 卖出 2 份，库存只减 1。
- **超卖**：库存 10 份，100 个请求同时通过判断 → 100 单成功。
- `CHECK (stock >= 0)` 只在写入值小于 0 时生效，对"写回 9"这种合法值无能为力。

#### 5.8.2 三种策略

| 策略 | SQL | 行为 | 用途 |
| :--- | :--- | :--- | :--- |
| `naive`（错误示范） | `SELECT stock …` 判断后 `UPDATE dish SET stock = #{新值} WHERE id = ?` | 写回**过期的绝对值**，丢失更新 | 仅实验对照 |
| `atomic`（默认） | `UPDATE dish SET stock = stock - #{n} WHERE id = ? AND stock >= #{n}` | 单语句当前读 + X 行锁，`affected rows` 判定 | 生产默认 |
| `pessimistic` | `SELECT stock … FOR UPDATE` 判断后 `UPDATE … SET stock = stock - #{n}` | 显式当前读 + 行锁持有到提交 | 教学 / 复杂规则 |

Mapper 定义（`setmeal` 表同形）：

```java
// naive：快照读 + 绝对值回写（刻意的错误示范，仅 experiments.enabled=true 时可用）
@Select("SELECT stock FROM dish WHERE id = #{id}")
Integer selectStock(@Param("id") Long id);
@Update("UPDATE dish SET stock = #{newStock} WHERE id = #{id}")
int updateStockAbsolute(@Param("id") Long id, @Param("newStock") int newStock);

// atomic：条件原子更新，1 = 成功，0 = 库存不足
@Update("UPDATE dish SET stock = stock - #{n} WHERE id = #{id} AND stock >= #{n}")
int deductAtomic(@Param("id") Long id, @Param("n") int n);

// pessimistic：显式行锁（当前读）
@Select("SELECT stock FROM dish WHERE id = #{id} FOR UPDATE")
Integer selectForUpdate(@Param("id") Long id);
@Update("UPDATE dish SET stock = stock - #{n} WHERE id = #{id}")
int deductLocked(@Param("id") Long id, @Param("n") int n);

// 回补库存（取消 / 拒单），只用相对更新
@Update("UPDATE dish SET stock = stock + #{n} WHERE id = #{id}")
int restore(@Param("id") Long id, @Param("n") int n);
```

#### 5.8.3 结算事务

```mermaid
sequenceDiagram
  participant C as 顾客端
  participant S as CheckoutService
  participant DB as MySQL/InnoDB
  C->>S: POST /api/user/checkout（头 Idempotency-Key）
  S->>DB: BEGIN（隔离级别 = 配置值）
  S->>DB: SELECT … FROM user WHERE id=? FOR UPDATE（锁用户行）
  S->>DB: 按幂等键查 orders.number（命中且是本人 → 直接返回）
  S->>DB: 读购物车 WHERE user_id=?（idx_cart 左前缀）
  S->>DB: 读默认地址（Q8）
  S->>DB: 读目录价 + 在售状态 → 生成快照，按 (type, id) 排序
  loop 逐行扣库存
    S->>DB: naive / atomic / pessimistic 三选一
    DB-->>S: affected rows / 行锁 / 3819
  end
  S->>DB: INSERT orders（status=1，快照字段，amount）
  S->>DB: INSERT order_detail（XOR dish_id/setmeal_id）
  S->>DB: DELETE 购物车
  S->>DB: COMMIT
  S-->>C: orderId、orderNumber、amount
```

```java
public CheckoutResult checkout(Long userId, CheckoutRequest req, String idempotencyKey,
                               StockStrategy strategy, Isolation isolation) {
    TransactionTemplate tt = new TransactionTemplate(txManager);
    tt.setIsolationLevel(isolation.value());            // DEFAULT 跟随 MySQL = REPEATABLE READ
    return tt.execute(status -> {
        userMapper.lockById(userId);                    // SELECT … FOR UPDATE：同一顾客的结算 / 加购串行化
        Optional<Orders> hit = orderMapper.selectByIdempotencyKey(idempotencyKey);   // 走 uk_orders_number；没带键则跳过
        if (hit.isPresent()) {
            if (!hit.get().getUserId().equals(userId)) throw new BusinessException(ErrorCode.DUPLICATE_KEY);
            return CheckoutResult.of(hit.get());          // 超时重发：返回首次结果，不再扣库存
        }
        List<CartLine> lines = cartMapper.selectByUser(userId);             // Q9
        if (lines.isEmpty()) throw new BusinessException(ErrorCode.CART_EMPTY);
        AddressBook addr = addressMapper.selectDefault(userId)              // Q8
                .orElseThrow(() -> new BusinessException(ErrorCode.NO_ADDRESS));
        List<CheckoutItem> items = pricingService.resolve(lines);            // 以目录价生成快照并排序
        stockDeductor.deduct(items, strategy);                              // 任一行失败 → 抛异常 → 整单回滚
        Orders order = orderAssembler.build(userId, addr, items, req, idempotencyKey);     // BigDecimal 计价
        orderMapper.insert(order);                                          // status=1, pay_status=0
        orderDetailMapper.batchInsert(order.getId(), items);
        cartMapper.deleteByUser(userId);
        return CheckoutResult.of(order);
    });
}
```

`deduct` 的逐行逻辑：

```java
for (CheckoutItem it : sortedItems) {              // 排序 = 确定性加锁顺序，见 5.8.5
    StockHandler h = handlerOf(it.type());        // dish | setmeal
    switch (strategy) {
        case NAIVE       -> { Integer s = h.selectStock(it.id());
                              if (s == null || s < it.qty()) throw INSUFFICIENT;
                              h.updateStockAbsolute(it.id(), s - it.qty()); }
        case ATOMIC      -> { if (h.deductAtomic(it.id(), it.qty()) == 0) throw INSUFFICIENT; }
        case PESSIMISTIC -> { Integer s = h.selectForUpdate(it.id());
                              if (s == null || s < it.qty()) throw INSUFFICIENT;
                              h.deductLocked(it.id(), it.qty()); }
    }
}
```

计价规则：单价取**目录价**（`dish.price` / `setmeal.price`），购物车里的 `amount` 只用于展示；`orders.amount = pack_amount + Σ(单价 × number)`；`order_detail.amount` 保存下单时的单价快照。

订单号与幂等：

- 前端每次结算生成一个 UUID 放在请求头 `Idempotency-Key`，结算成功前一直保留；超时、断网后的重发带同一个值。
- 服务端把 UUID 去掉连字符、转小写，拼成 `ORD + 32 位 hex`（35 字符；`orders.number` 是 `VARCHAR(50)`，已核对）写入唯一的 `orders.number`。结算开头的幂等查询就走 `uk_orders_number`，不需要加表加列。
- 命中且属于本人 → 直接返回首次的订单，不再扣库存；命中但属于别人 → 40901；没带这个头 → 跳过幂等查询，订单号退回 `ORD + yyyyMMddHHmmss + 6 位随机数`（Swagger / curl 手测时用）。
- 同一顾客的两个并发请求被用户行锁串行化，后到的那个一定能查到先到者已提交的订单。前提是幂等查询是事务里**第一条普通 SELECT**：RR 的读视图在它执行时才建立，此时已经在获锁之后。
- `setIsolationLevel` 在 Spring 6.x 接收的是 int，所以传 `isolation.value()`；`DEFAULT` 跟随 MySQL，即 REPEATABLE READ。

#### 5.8.4 隔离级别与各策略行为

MySQL 默认 REPEATABLE READ（RR）。RR 下普通 `SELECT` 是**快照读**，`UPDATE` / `FOR UPDATE` 是**当前读**并加 X 锁。

| 策略 | RR 下的表现 | READ COMMITTED 下的表现 | 结论 |
| :--- | :--- | :--- | :--- |
| naive | 两个事务读到同一快照，后提交者覆盖前者 → **静默超卖**，CHECK 不触发 | 同样超卖 | 错误示范 |
| atomic | `UPDATE` 当前读 + 行锁串行化，第二个事务等第一个提交后基于新值计算，不够则 `WHERE` 不命中 | 同样正确 | 推荐默认 |
| pessimistic | `FOR UPDATE` 显式锁；经二级索引定位时会加 next-key 锁 | 以记录锁为主，无间隙锁 | 正确，锁持有时间更长 |

要点：naive 的问题不是"隔离级别不够"，而是**应用层把读和写拆成了两步**。换到 READ COMMITTED 也救不了，必须改成单语句原子更新或显式加锁。这正是报告第 4 节要讲的核心。

#### 5.8.5 多行锁与死锁规避

一辆购物车多件商品时，每个事务要锁多行。两个事务以不同顺序加锁就会死锁（MySQL 报 `1213`，自动回滚其中一个）。

- **规则**：扣库存前按 `(商品类型, 商品 id)` 升序排序，所有事务按同一顺序加锁 → 环等待不可能出现。
- **总顺序**：`user` 行 → 菜品（id 升序）→ 套餐（id 升序）。结算、加购、取消回补、管理端改库存全部遵守；取消回补先锁订单行，再按同样顺序锁商品。
- atomic 策略同样持锁到提交，**同样需要排序**，不是"无锁"。
- M0：死锁 / 锁等待超时映射为 50301，提示重试。M1：整个结算最多重试 3 次（事务已完整回滚，重试安全）。
- 可选演示（M1）：故意不排序 + 高并发多商品购物车 → 复现 `1213`；排序后消失。

#### 5.8.6 回补库存与幂等

```sql
-- 顾客取消
UPDATE orders SET status = 6, cancel_time = NOW()
WHERE id = ? AND user_id = ? AND status IN (1, 2);
-- 管理端取消（拒单是其中 2 → 6 的特例，另写 rejection_reason）
UPDATE orders SET status = 6, cancel_time = NOW()
WHERE id = ? AND status IN (1, 2, 3);
-- affected rows = 0 时回查状态：已是 6 → 直接返回（幂等）；否则 40900
```

同一个事务内：先条件更新状态，成功后按 `order_detail` 逐行 `stock = stock + n`；已支付的同时 `pay_status = 2`（退款）。已支付但未接单的订单（status 2）顾客也可取消。

**库存只回补一次**：状态翻转就是闸门 —— 只有一个事务能把 `status` 改成 6，也只有它执行回补。之后无论顾客再点几次、定时任务扫到几次，都走"已是 6 → 直接返回"的分支。

库存扣减时点是**下单**而非支付，所以未支付订单会占用库存：M0 靠手动取消回补；M1 加定时任务，15 分钟未支付自动取消（`WHERE status = 1 AND order_time < ?`，走 `idx_orders_status_time` 左前缀）。

#### 5.8.7 套餐库存

默认语义：`stock` 是"该 SKU 可售份数"。买套餐只扣 `setmeal.stock`，**不联动扣**组成菜品的 `dish.stock`。可选（M1）：联动扣减模式，用于演示多表加锁顺序。

联动模式有一个前提：**套餐组成必须不可变**。联动模式下取消回补要按 `setmeal_dish.copies` 算出每个组成菜品应回补的份数；如果商家在这之间改了配方，旧订单就会按新配方回补，库存立刻算错。所以开启联动模式前二选一：被订单引用过的套餐不允许改组成（要改就新建一个套餐），或者回补时用下单时的组成快照。默认语义只回补 `setmeal.stock`，不受配方变更影响，这也是它作为默认的原因之一。

#### 5.8.8 策略切换

| 开关 | 位置 | 说明 |
| :--- | :--- | :--- |
| `CHECKOUT_STRATEGY` / `CHECKOUT_ISOLATION` | `.env` | 全局默认，`atomic` + `DEFAULT` |
| `X-Stock-Strategy` / `X-Isolation-Level` 请求头 | 压测客户端 | 仅 `EXPERIMENTS_ENABLED=true`（dev / stress）时生效，生产式配置忽略 |

#### 5.8.9 压测工具与实验设计

工具是 `stress` profile 下的 `CommandLineRunner`：JDK 21 虚拟线程 + `java.net.http.HttpClient`，直连 `http://127.0.0.1:8080`，并用同一个 `DataSource` 做准备和校验。无额外依赖。

压测是**两个进程**：先起服务进程（`dev` 配置 + `EXPERIMENTS_ENABLED=true`，正常监听 8080），再起压测进程（`stress` profile，`web-application-type=none`，跑完即退出）。`stress` 自己不提供 HTTP 服务。

N 个请求**各用不同顾客**：同一顾客的请求会被用户行锁串行化，看起来"永远不超卖"，其实掩盖了库存竞争。每个请求带不同的 `Idempotency-Key`。

**流程**

1. 准备：创建 N 个 `stress_` 前缀测试用户及其地址，各放 1 件指定商品进购物车，逐个登录拿 JWT；把目标商品库存重置为 S。
2. 压测：N 个并发请求同时下单，每单 1 件。
3. 校验：读最终库存，统计成功 / 失败（按错误码分类）与售出份数。
4. 清理：删除测试订单、明细、用户（按 `stress_` 前缀），恢复库存。
5. 输出：`results/stress_<策略>_<隔离级别>_N<并发>_<时间戳>.csv`，并在控制台打印 Markdown 汇总表。

**变量**：策略 { naive, atomic, pessimistic } × 隔离 { REPEATABLE_READ, READ_COMMITTED } × 并发 N { 20, 100, 200 }，库存 S = 10（故意让 N > S 才能看出超卖）。

**指标**：success、failed_422（库存不足）、failed_db（3819 / 1213 / 1205）、finalStock、sold、oversold = max(0, sold − S)、invariant（S − finalStock == sold）、p50 / p95 延迟、吞吐。

**预期结果**

| 策略 | sold | finalStock | oversold | invariant |
| :--- | :-: | :-: | :-: | :-: |
| naive | ≈ N | ≈ S − 少量 | 远大于 0 | 不成立 |
| atomic | = S | 0 | 0 | 成立 |
| pessimistic | = S | 0 | 0 | 成立 |

附带发现（写进报告）：Hikari 连接池大小（`DB_POOL_SIZE`）决定同时进入数据库的事务数，是吞吐上限；把它作为压测的一个自变量，可以看到吞吐先升后平台。

---

## 6. 分页：OFFSET 与键集

同一端点两种模式，对应 B 的实验 2：

| 模式 | 参数 | SQL | 适用 |
| :--- | :--- | :--- | :--- |
| offset | `page`、`size` | `ORDER BY order_time DESC, id DESC LIMIT ? OFFSET ?` | 管理端浅翻页 |
| keyset | `cursor`、`size` | `WHERE user_id=? AND (order_time < ? OR (order_time = ? AND id < ?)) ORDER BY order_time DESC, id DESC LIMIT ?` | 顾客端无限滚动、大数据深翻页 |

- `orders.order_time` 是秒级 `DATETIME`，同一秒多单很常见，所以必须用 `(order_time, id)` 二元组做游标，A 的索引 `idx_orders_user_time_id` 正好覆盖这个排序。
- 游标编码：`Base64URL(时间毫秒 + ":" + id)`，不透明；取 `size + 1` 条判断 `hasMore`。
- 顾客端 M0 先用 offset 翻页，M1 切到 keyset 无限滚动。

---

## 7. 预聚合与 ETL

- `POST /api/admin/sales/refresh` 原样执行 `02_views_and_queries.sql` Part 3 的 upsert（幂等，靠 `uk_daily_sales_date_dish`）。
- `GET /api/admin/sales/daily?source=live|preagg` 返回同一语义的结果（Q15a vs Q15b），`explain=true` 时附带 `EXPLAIN` 输出，管理端可并排展示两个计划。
- 刷新时机：M0 手动点按钮；M1 加每日定时 + 订单完成后触发一次（语句幂等，重复执行无副作用）。

---

## 8. 一键启动（README）

### 8.1 README 结构

1. 项目简介 + 架构图
2. 技术栈与版本
3. 环境要求：JDK 21、Node 22、MySQL 8.x
4. 一键启动（Windows `start.bat` / macOS·Linux `./start.sh`）
5. 手动分步启动
6. 数据库初始化与重置（`01 → 03 → 02`；只对空库初始化，`--reset` 需确认，规则见 8.2）
7. 测试账号（员工 `admin / 123456`；顾客模拟登录选种子用户）
8. API 文档地址 + 端点速查表
9. 并发扣库存实验：命令、变量、结果表
10. 目录结构与分工
11. 常见问题

### 8.2 启动脚本流程

```text
1. 检查 java：JAVA_HOME 或 PATH，缺失 → 打印 winget 安装命令并退出
2. 检查 MySQL：探测 3306 端口；未监听 → 尝试 net start 已注册服务，
   否则提示运行 MYSQL_HOME 下的启动脚本
3. 检查 .env：不存在 → 从 .env.example 复制并提示填写 DB_PASSWORD
4. 安装依赖：frontend/node_modules 缺失 → npm.cmd install
5. 初始化数据库：仓库根没有 .db-initialized 标记（首次）或带 --reset（输入 Y 确认）
   → mvnw spring-boot:run -Dspring-boot.run.profiles=dbinit（--reset 时追加 --app.dbinit.force=true）
6. 启动后端：mvnw spring-boot:run（dev profile），轮询 /actuator/health
7. 启动前端：npm.cmd run dev
8. 打开浏览器 http://localhost:5173
```

两种运行模式：

| 模式 | 命令 | 说明 |
| :--- | :--- | :--- |
| dev（默认） | `start.bat` | 后端 8080 + Vite 5173，热更新；Vite 把 `/api` 代理到后端，前端不需要 CORS 配置 |
| prod（演示） | `start.bat --prod` | `npm run build` 产物放进 `static/`，只跑一个 jar，浏览器开 8080 |

`dbinit` profile 用 Spring 的 `ResourceDatabasePopulator` 通过 JDBC 按顺序执行 `01 → 03 → 02`，不依赖 `mysql` 命令行（已核对：三个脚本只有普通语句，没有 `DELIMITER` 之类的客户端指令）；README 同时保留 A 的 `source` 方式作为替代。

**初始化的数据安全规则**（普通启动绝不删数据。`01_schema.sql` 开头就是一串 `DROP TABLE`，规则都是为它定的）：

1. `dbinit` 先查目标库的表数量：**空库才执行**；非空且没带 `--reset` → 打印"数据库非空，拒绝初始化"并退出。
2. 启动脚本用仓库根的 `.db-initialized` 标记判断"是否首次"（成功初始化后创建，已加入 `.gitignore`）。这只是便利措施，第 1 条才是硬防线。
3. `--reset` 是独立的显式动作，不绑定到普通启动；执行前打印"将清空 food_delivery_db 的全部数据"，要求输入 `Y`。
4. 后端每次启动（默认 / `dev`）先查 `information_schema.tables`：12 张表齐全 → 正常启动，不碰数据；一张都没有 → 提示先初始化并退出；缺表 → 判定为"部分初始化"，列出缺失的表并退出，不自动 DROP。
5. B 灌入 1k → 500k 阶梯数据后，这个库就是"非空"，任何启动方式都不会触发初始化；要重置，先由 B 确认数据可丢弃。
6. 种子脚本带显式主键、不幂等，所以只允许对空库执行一次；出现 `Duplicate entry` 说明违反了第 1 条。

### 8.3 常见问题（写进 README）

| 现象 | 处理 |
| :--- | :--- |
| 首次构建 Maven 下载慢或失败 | 项目自带 `.mvn/settings.xml` 配阿里云镜像，`.mvn/maven.config` 引入它 |
| `npm` 报禁止运行脚本 | 用 `npm.cmd` |
| `ERROR 2003` 连不上 MySQL | 运行 `start-mysql.bat`，等 2–3 秒 |
| 8080 / 5173 被占用 | `stop.bat` 或改 `SERVER_PORT` |
| `Access denied` | 检查 `.env` 的 `DB_USER` / `DB_PASSWORD` |
| 菜单为空 | 没跑 `dbinit`，或只跑了 `01` 没跑 `03` |
| 启动报"数据库非空，拒绝初始化" | 正常保护。确实要清空时用 `start.bat --reset` 并输入 `Y` |
| 启动报"部分初始化，缺少表：…" | 库里表不全。确认数据不需要后 `--reset`；需要保留就找 A 手工补表 |
| 初始化报 `Duplicate entry` | 对非空库重复执行了 `03`。按 8.2 的规则只对空库初始化 |

---

## 9. 前端设计（frontend/）

### 9.1 技术栈与工程结构

JavaScript + JSDoc 类型注释；Vue 3.5 `<script setup>`；Vite 8；Vue Router 5；Pinia 4；Element Plus 按需引入（`unplugin-vue-components` + `unplugin-auto-import`）；Axios。

```text
frontend/src/
├── api/            按端点分文件：menu.js、cart.js、order.js、address.js、admin/*.js
├── router/         index.js + 两个 children 路由组（/ 与 /admin）
├── stores/         auth.js、cart.js、ui.js
├── composables/    useViewport.js、useInfiniteList.js、useMoney.js
├── views/user/     Login、Home、Cart、Checkout、OrderList、OrderDetail、Address
├── views/admin/    Login、Dashboard、Orders、Dish、Category、Setmeal、Employee、Users、Sales
├── components/user/     CategoryNav、DishCard、FlavorPicker、CartBar、CartSheet
├── components/admin/    StatusTag、OrderTable、OrderCards、SalesChart
├── styles/         tokens.css（断点/颜色/间距变量）、base.css、user.css、admin.css
└── utils/          request.js（axios 实例）、format.js
```

### 9.2 路由与布局

| 路由组 | 布局 | 守卫 |
| :--- | :--- | :--- |
| `/`（顾客端） | `UserLayout`：手机底部 Tab（Home / Cart / Orders / Me），平板双栏，桌面三栏 | 无 token → 跳登录页并带回跳地址 |
| `/admin`（管理端） | `AdminLayout`：侧栏 + 顶栏 | 非 `ADMIN` → 跳管理端登录 |

### 9.3 顾客端页面

| 页面 | 功能 | 数据来源 | 关键交互 |
| :--- | :--- | :--- | :--- |
| Login | 模拟登录：输入手机号或选择种子用户 | `POST /user/login` | 登录后回跳 |
| Home | 分类导航 + 菜单 + 搜索 | `/menu`、`/dish/{id}/flavors`、`/setmeal/{id}`、`/search` | 点菜品卡片弹出规格层（口味必选校验）；加购有抛物线反馈 |
| Cart（底部弹层 / 侧栏） | 列表、改数量、清空 | `/cart` | 合计只展示后端返回值 |
| Checkout | 选地址、备注、餐具、打包费 | `/address`、`/checkout` | 提交期间禁用按钮；每次结算生成一个 `Idempotency-Key` 并保留到成功为止，超时重发带同一个值；42201 按 `details` 提示具体哪个菜不足、还剩几份 |
| Pay | 模拟支付 | `POST /orders/{id}/pay` | 15 分钟倒计时（M1） |
| OrderList | 按状态筛选，无限滚动 | `/orders?mode=keyset` | 下拉刷新、骨架屏 |
| OrderDetail | 明细、状态时间线、取消 | `/orders/{id}`、`/orders/{id}/cancel` | 状态用时间线展示 |
| Address | 列表、增删改、设默认 | `/address` | 默认地址唯一由后端保证 |

### 9.4 管理端页面

| 页面 | 功能 | 数据来源 |
| :--- | :--- | :--- |
| Login | 员工登录 | `POST /admin/employee/login` |
| Dashboard | 今日订单数、营业额、待接单 | `/stats/dashboard` |
| Orders | 状态 Tab + 看板，接单 / 拒单 / 出餐 / 完成 | `/admin/orders?status=`（5 秒轮询，M1 改 SSE） |
| Dish / Setmeal / Category | CRUD、搜索、排序、起售停售 | `/admin/dish` 等；下架前弹窗展示 Q6 结果 |
| Employee / Users | 员工管理、按手机号查用户 | `/admin/employee`、`/admin/users` |
| Sales | 单品销量、每日榜单、live / 预聚合切换与 `EXPLAIN` 对比 | `/admin/sales/*` |

### 9.5 API 层与状态

- `utils/request.js`：axios 实例，请求拦截器带 `Authorization: Bearer`；响应拦截器：`code !== 0` 时按错误码统一提示，401 清 token 跳登录。
- Pinia：`auth`（token、用户信息，持久化到 `localStorage`）、`cart`（数量角标）、`ui`（底部弹层、设备断点）。
- 金额：后端返回两位小数字符串，前端只格式化不计算。

---

## 10. 多设备适配策略

### 10.1 断点体系

| 代号 | 宽度 | 典型设备 | 顾客端 | 管理端 |
| :--- | :-: | :--- | :--- | :--- |
| xs | < 640 | 手机竖屏 | 底部 Tab；分类横向滑动；单列卡片；购物车为底部弹层 | 汉堡菜单；表格切卡片；顶部提示"建议用平板或电脑" |
| sm | 640–767 | 手机横屏 / 小平板 | 同 xs，双列卡片 | 同 xs，双列卡片 |
| md | 768–1023 | 平板 | 左侧分类栏 160px + 右侧 2–3 列；购物车侧滑抽屉 | 侧栏折叠为 64px 图标；表格紧凑；弹窗改全屏抽屉 |
| lg | 1024–1279 | 笔记本 | 左分类导航 200px + 中间 3 列 + 右侧粘性购物车 320px | 完整侧栏 220px + 完整表格 |
| xl | ≥ 1280 | 桌面 | 同 lg，内容区最大 1280px 居中 | 同 lg，侧栏可折叠 |

### 10.2 实现手段

| 手段 | 做法 |
| :--- | :--- |
| Mobile-first CSS | 样式默认按 xs 写，用 `@media (min-width: …)` 向上增强 |
| 设计变量 | `tokens.css` 定义 `--bp-*`、颜色、间距、圆角、阴影，两套布局共用 |
| 流式字号 | `clamp()` 做标题字号，避免小屏溢出 |
| 结构切换 | `useViewport()` 封装 `matchMedia`，JS 层面决定"表格还是卡片"，**不做 UA 嗅探** |
| 触控 | 可点区域 ≥ 44×44px；`touch-action: manipulation` 去掉 300ms 延迟；`:hover` 包在 `@media (hover: hover)` 内 |
| 安全区 | `<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">` + `env(safe-area-inset-bottom)` 垫高底部栏 |
| 输入 | 输入框字号 ≥ 16px 防止 iOS 自动缩放；数量框用 `inputmode="numeric"` |
| 图片 | 固定 `aspect-ratio` + `object-fit: cover` + `loading="lazy"`，避免布局抖动；加载失败显示占位色块 |
| 高度 | 用 `100dvh` 代替 `100vh`，避免移动端地址栏遮挡 |
| 长文本 | 名称两行省略、按钮文案允许换行 |
| 动效 | 尊重 `prefers-reduced-motion` |
| 暗色模式（M3 可选） | `prefers-color-scheme` + Element Plus 暗色主题 |
| 包体 | 路由级代码分割；Element Plus 按需引入，减少手机端首屏体积 |

### 10.3 真机与测试矩阵

| 设备 | 视口 | 检查点 |
| :--- | :--- | :--- |
| iPhone SE | 375 × 667 | 最窄屏：底部 Tab 不遮挡、按钮不换行 |
| iPhone 14 | 390 × 844 | 安全区、底部弹层 |
| Pixel 7 | 412 × 915 | Android Chrome、Material 键盘 |
| iPad mini | 768 × 1024 | md 断点：双栏切换 |
| iPad Pro 横屏 | 1366 × 1024 | 管理端完整侧栏 |
| 笔记本 | 1280 × 800 | lg 断点、纵向空间紧张时的滚动 |
| 桌面 | 1440 / 1920 | 居中限宽、不拉伸变形 |
| 任意 | 200% 缩放 / 横竖屏切换 | 文本溢出、布局重排 |

真机联调：`npm.cmd run dev -- --host` 后手机访问 `http://<电脑局域网 IP>:5173`，Vite 把 `/api` 代理到后端，手机只需能访问 Vite，MySQL 继续只监听 `127.0.0.1`。

---

## 11. 测试与验证

### 11.1 测试分层

| 层 | 做法 |
| :--- | :--- |
| 单元测试（JUnit） | 金额计算（`BigDecimal`）、状态机允许矩阵、游标编解码、订单号派生 |
| 集成测试 | 连真实 MySQL，`@Transactional` 测试结束回滚；并发测试用 `stress_` 前缀数据并自清理，默认 `@EnabledIfSystemProperty` 关闭 |
| 冒烟脚本 | `scripts/smoke.ps1`：登录 → 菜单 → 加购 → 下单 → 支付 → 接单，逐端点断言 |
| 前端 | 第 10.3 节设备矩阵手工验收；M2 加 ESLint + Vitest（工具函数）；M3 可选 Playwright 三种视口冒烟 |
| 并发正确性 | 11.2 的场景表，每个用例都要满足四条不变量 |
| 压测 | 5.8.9 的实验矩阵，结果表入 `results/` |

### 11.2 并发正确性测试（验收用）

5.8.9 的压测是给报告出数的**对照实验**；本节是**正确性验收**：用 atomic 和 pessimistic 两种正确策略各跑一遍，每个用例都必须满足下面的不变量。它不替代 B 的性能实验，比的是"对不对"，不是"快不快"。

写法：`ExecutorService + CountDownLatch` 让请求尽量同时开始；每个请求用**不同顾客**（同一顾客会被用户行锁串行化，掩盖库存竞争）；数据统一 `stress_` 前缀并自清理。

| 场景 | 初始条件 | 必须成立 |
| :--- | :--- | :--- |
| 单品超卖 | 库存 10，50 个请求各买 1 | 成功订单恰好 10；最终库存 0；无负库存；失败请求无订单 |
| 数量大于 1 | 库存 S，随机购买 q | 成功明细数量之和 = S − 最终库存 |
| 多商品部分缺货 | 一件有货、一件缺货 | 整单失败；有货商品库存回滚；购物车保留 |
| 重复提交 | 同一顾客、同一 `Idempotency-Key` 并发 / 超时重发 | 只产生一个订单，只扣一次库存，后到的请求拿到首次结果 |
| 商品已下架 | 购物车里的菜在结算前被下架 | 42202；整单失败；库存不变；`details` 指出是哪件 |
| 套餐联动（M1，联动模式） | 套餐含 `copies > 1` | 套餐和每个组成菜品都按 数量 × copies 精确扣减 |
| 单品 + 套餐竞争（M1，联动模式） | 同一菜品同时走单品和套餐两条路径 | 汇总需求正确，无漏扣，无负库存 |
| 状态竞争 | 两个管理员同时接同一单 | 只有一次成功，另一次 40900 |
| 取消回补 | 已支付订单取消；随后再取消一次 | 库存只回补一次；第二次幂等返回 |
| 死锁压力 | 混合顺序的多商品购物车 | 排序加锁后无永久失败、无错误库存；`1213` 只出现在"故意不排序"的演示用例里 |

每个用例结束时断言：

```text
初始库存 = 最终库存 + 成功订单的扣减量
成功响应数 = 本次持久化的订单数
失败请求不留 orders / order_detail，购物车不变
库存始终 >= 0
```

同一批用例在 `REPEATABLE_READ` 和 `READ_COMMITTED` 下的结果必须相同：正确性来自锁、条件更新和约束，而不是隔离级别。RR 与 RC 的快照读差异（不可重复读演示）单独写一个教学用例，不与超卖结论混在一起。

### 11.3 完成定义

只有下列各项在干净环境真实通过，才能把对应里程碑标成"完成"；写进 README 和第 4 节的数字必须是这些运行的实测输出：

1. 后端测试（`mvnw.cmd test`）全部通过，含 11.2 的全部用例。
2. `scripts/smoke.ps1` 逐端点通过。
3. 5.8.9 的压测矩阵跑完，结果表入 `results/`。
4. 前端 `npm.cmd run build` 成功。
5. 一台新机器按 README 从空库启动成功，且全程没有手动改库。

---

## 12. 迭代路线图

### M0 最小实现（主链路跑通）

**范围**：后端骨架（配置、Result、异常、JWT、两类登录）；端点 Q1、Q2、Q4、Q5、Q8、Q9、Q10a、Q11、Q13 + checkout（仅 atomic；含锁用户行与 `Idempotency-Key`）+ 模拟支付 + 取消 + 接单 / 拒单 + ETL 刷新 + 看板统计；顾客端 4 页（登录、首页、购物车、结算）+ 订单列表 / 详情；管理端 3 页（登录、订单看板、概览）；`start.bat` / `start.sh`、`dbinit`、README v1、`.gitignore`、`git init`；基础响应式（手机 + 桌面两档）。

**验收**：手机模拟和桌面浏览器各走通"登录 → 选菜 → 加购 → 下单 → 支付 → 接单 → 完成"；Swagger 可用；一台新机器按 README 能启动。

### M1 高级功能

三模式扣库存 + 隔离级别切换 + 压测工具 + 结果表；键集分页与无限滚动；Q15a/b 切换 + `EXPLAIN` 面板；分类 / 菜品 / 套餐 / 员工 CRUD（Q3、Q6、Q7、Q14）；地址完整管理；未支付超时自动取消；死锁重试；BCrypt 升级；看板 SSE；可选套餐联动扣减与死锁演示。

**验收**：压测三策略 × 两隔离级别的对照表完整；11.2 的并发正确性用例在两种隔离级别下全部通过；`EXPLAIN` 面板能看到 Q12 / Q14 的 `Using index`。

### M2 前端完善

骨架屏、空态、错误提示、防抖搜索、图片懒加载、乐观更新、确认弹窗（取消 / 拒单原因）、状态徽标与时间线、ECharts 统计、ESLint / Prettier、Vitest；可选 vue-i18n 中英切换、暗色模式。

### M3 多设备匹配

落实第 10 节：五档断点、`useViewport` 结构切换、顾客端三形态（手机 Tab → 平板双栏 → 桌面三栏）、管理端三形态、触控 / 安全区 / 输入细节、设备矩阵验收、局域网真机测试。

**验收**：第 10.3 节矩阵逐项通过，无横向滚动、无遮挡、无文字溢出。

---

## 13. 风险与对策

| 风险 | 影响 | 对策 |
| :--- | :--- | :--- |
| 首次 Maven 下载慢或失败 | 无法启动 | 项目内 `.mvn/settings.xml` 配阿里云镜像；README 说明 |
| winget 安装 JDK 需 UAC | 安装阻塞 | 用户在弹窗确认；失败则改用绿色版 zip |
| MySQL 未启动 | 连不上库 | 启动脚本探测端口并提示 |
| B 的生成器未就绪 | 统计页数据少 | 先用 `03_seed` + 压测订单；接口按 5.5 并行开发 |
| A 调整表结构 | mapper 失效 | `sql/` 是唯一事实源；变更走 issue；集成测试兜底 |
| 压测污染数据 | 数据错乱 | 测试数据统一 `stress_` 前缀并自清理；`--reset` 可重建 |
| 启动脚本误判"首次" | 清空 B 的阶梯数据，实验要重跑 | `dbinit` 只对空库执行，非空库拒绝；`--reset` 需输入 Y（8.2） |
| Vue Router 5 / Pinia 4 与旧教程不同 | 代码跑不通 | 以官方文档为准，锁版本 |
| `npm.ps1` 被策略拦截 | 脚本失败 | 全部用 `npm.cmd` |

---

## 14. 给 D 的交付清单

| 交付物 | 内容 | 时点 |
| :--- | :--- | :--- |
| 架构图 | 第 3 节 Mermaid，可导出 PNG | M0 结束 |
| 接口映射表 | 5.5 + 5.6，第 4 节用精简版 | M0 结束 |
| 并发与隔离论述 + 结果表 | 5.8 + 压测结果 | M1 结束 |
| 正确性验证表 | 11.2 各用例的实测输出（场景、初始库存、并发数、成功 / 失败、最终库存、不变量是否成立） | M1 结束 |
| 第 4 节英文初稿 | `docs/report_section4_implementation_en.md` | M1 结束更新数据后终稿 |
| 截图 | 顾客端三形态、管理端两形态、Swagger、`EXPLAIN` 面板 | M3 结束 |

---

## 附录 A · 错误码

见 5.3。

## 附录 B · 环境变量

| 变量 | 默认 | 说明 |
| :--- | :--- | :--- |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `127.0.0.1` / `3306` / `food_delivery_db` | |
| `DB_USER` / `DB_PASSWORD` | `root` / 空 | 密码只放 `.env` |
| `DB_POOL_SIZE` | 20 | Hikari 最大连接数，压测自变量之一 |
| `JWT_SECRET` | 空 | 必填 |
| `SERVER_PORT` | 8080 | |
| `CHECKOUT_STRATEGY` | `atomic` | `naive` / `atomic` / `pessimistic` |
| `CHECKOUT_ISOLATION` | `DEFAULT` | `DEFAULT` / `READ_COMMITTED` / `REPEATABLE_READ` |
| `EXPERIMENTS_ENABLED` | `false` | 允许请求头切策略 |
| `MYSQL_HOME` | 空 | 供启动脚本定位便携版 MySQL |

## 附录 C · 术语对照

| 中文 | English | 备注 |
| :--- | :--- | :--- |
| 扣库存 | stock deduction | |
| 丢失更新 | lost update | |
| 超卖 | overselling | |
| 快照读 / 当前读 | snapshot read / current read | InnoDB 术语 |
| 键集分页 | keyset (cursor) pagination | |
| 预聚合 | pre-aggregation | `daily_sales_summary` |
| 覆盖索引 | covering index | Index-Only Scan |
| 幂等键 | idempotency key | 同一请求重发只生效一次 |
| 不变量 | invariant | 并发测试里必须始终成立的等式 |
