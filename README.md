# 高校实验室设备预约与审批系统

> 课程：工业互联网应用系统后端技术 · 期末开放性考试（课程设计）
> 技术栈：Vue 3 + Spring Boot 3.5 + Spring Security + JWT + Spring Data JPA + MySQL 8

---

## 1. 项目简介

- **题目名称**：高校实验室设备预约与审批系统
- **解决什么问题**：高校实验室的贵重设备（GPU 服务器、实验平台、交换机机柜等）传统上依靠线下登记或群聊预约，存在重复预约、审批不留痕、设备去向不清、权限混乱等问题。本系统把"设备信息维护 → 学生提交预约 → 实验室老师审核 → 设备管理员办理领用/归还"搬到线上，并通过 RBAC 控制不同角色能调用的接口，所有关键操作都在后端强制校验。
- **目标用户**：
  - **学生**：查询实验室与设备，提交、修改、取消自己的预约单；
  - **实验室老师**：审核学生的预约申请（通过 / 驳回）；
  - **设备管理员**：维护实验室与设备信息，办理设备领用与归还；
  - **超级管理员**：管理用户、角色、权限，并可进行所有业务操作。

---

## 2. 信息表

| 姓名 | 学号 | 负责模块 | 主要文件 / 目录 |
| --- | --- | --- | --- |
| 杨兴魁 | 24219111336 | 全部模块：需求分析、数据库设计、后端、前端、测试、文档 | `backend/`、`frontend/`、`docs/`、`scripts/`、`README.md` |

（个人独立完成。）

---

## 3. 技术栈

| 层次 | 技术 | 版本 | 说明 |
| --- | --- | --- | --- |
| JDK | OpenJDK | 24.0.1（编译目标 Java 17） | `pom.xml` 中 `java.version=17`，JDK 17 及以上均可运行 |
| 后端框架 | Spring Boot | 3.5.16 | `spring-boot-starter-web` |
| 安全框架 | Spring Security | 6.x（随 Boot 管理） | 无状态 JWT + `@PreAuthorize` 接口级权限 |
| ORM | Spring Data JPA / Hibernate | 6.x | `ddl-auto=none`，表结构由 SQL 脚本管理 |
| 数据库 | MySQL | 8.0.29 | InnoDB、utf8mb4，库名 `lab_reservation` |
| JWT | jjwt | 0.12.6 | HS512 签名，有效期 2 小时 |
| 接口文档 | springdoc-openapi | 2.8.17 | Swagger UI：`/swagger-ui.html` |
| 参数校验 | Jakarta Bean Validation | 3.x | `@Valid` + `@NotBlank/@Pattern/@Future` 等 |
| 前端 | Vue 3 + vue-router | 3.5.48 / 4.x | Vite 6 构建，原生 `fetch` 调用接口 |
| 运行环境 | Node.js / npm | 22.23.4 / 10.9.9 | 仅用于启动前端开发服务器 |
| 构建工具 | Maven | 3.9.9 | `mvn spring-boot:run` |
| 缓存 | Redis | 未使用（可选） | 任务书列为可选项；本项目用 `sys_user.token_version` 实现退出登录 Token 失效，不依赖 Redis |

---

## 4. 系统架构

### 4.1 系统架构图

![系统架构图](docs/diagrams/architecture.png)

系统由浏览器（演示端）、Vue 3 前端（端口 5173）、Spring Boot 3 后端（端口 8080）与 MySQL 8（端口 3306）组成。前端开发服务器通过 Vite 代理把 `/api` 请求转发到后端；后端无状态运行，只依赖 MySQL 这一持久化数据库。任务书中列为可选的 Redis 未启用，退出登录失效改用用户表的 `token_version` 字段实现（详见 4.3 与 5.4）。

### 4.2 后端分层与包结构

后端严格遵循 MVC 分层：**Controller 只做参数接收和返回，业务逻辑全部在 Service，数据访问在 Repository**，接口入参使用 DTO、出参使用 VO，不直接把数据库实体返回给前端（实体 `User.password` 另有 `@JsonIgnore` 兜底）。

```
backend/src/main/java/com/wzu/labreserve/
├── LabReservationApplication.java   启动类
├── common/                          公共组件
│   ├── Result.java                  统一响应 {code, message, data}
│   ├── PageResult.java              分页结构 {total, page, size, records}
│   ├── BusinessException.java       业务异常（携带 HTTP 状态码）
│   └── GlobalExceptionHandler.java  全局异常处理（400/401/403/404/405/409/500）
├── config/
│   ├── SecurityConfig.java          SecurityFilterChain、CORS、BCryptPasswordEncoder
│   ├── JacksonConfig.java           LocalDateTime 统一格式 yyyy-MM-dd HH:mm:ss
│   └── OpenApiConfig.java           Swagger 文档信息与 Bearer 认证配置
├── security/
│   ├── JwtUtil.java                 JWT 签发与解析
│   ├── JwtAuthenticationFilter.java 认证过滤器：验签、查库校验状态与版本、加载权限
│   ├── RestAuthenticationEntryPoint.java  未登录 / Token 失效 → 401 JSON
│   ├── RestAccessDeniedHandler.java       无权限 → 403 JSON
│   └── SecurityUtils.java           读取当前登录用户、判断权限
├── controller/                      Auth / User / Role / Permission / Lab / Equipment / Reservation
├── service/                        6 个业务接口 + impl/ 6 个实现类
├── repository/                     6 个 Spring Data JPA 接口（JPQL 分页与条件查询）
├── entity/                         User、Role、Permission、Lab、Equipment、Reservation
├── dto/                            请求参数对象（带 Bean Validation 注解）
└── vo/                             返回给前端的视图对象（不含密码等敏感字段）

backend/src/main/resources/
├── application.properties          数据源、JPA、SQL 初始化、JWT、Swagger 配置
└── db/
    ├── schema.sql                  一键建库建表脚本（8 张表）
    └── data.sql                    种子数据脚本（幂等，可重复执行）
```

| 层 | 职责 | 示例 |
| --- | --- | --- |
| Controller | 接收请求参数（`@Valid`）、调用 Service、包装 `Result` 返回；接口级权限用 `@PreAuthorize` 声明 | `ReservationController#audit` |
| Service | 业务规则：参数业务校验、时间段冲突检测、状态机校验、数据归属校验、`@Transactional` 事务 | `ReservationServiceImpl#use` |
| Repository | 数据访问：Spring Data JPA 派生查询 + JPQL 自定义分页/条件查询 | `ReservationRepository#search` |

### 4.3 一次请求从登录、携带 Token 到权限校验的完整流程

![请求与权限校验流程](docs/diagrams/request-flow.png)

1. **登录**：`POST /api/auth/login` → `AuthServiceImpl` 按用户名查询 `sys_user`（联查角色、权限）→ BCrypt 比对密码、检查账号是否启用 → 签发 JWT（载荷 `sub=用户ID`、`username`、`tv=token_version`、2 小时过期）→ 返回 `token` 及当前用户的角色、权限列表。用户名不存在与密码错误统一返回 `401 用户名或密码错误`。
2. **携带 Token 访问接口**：前端在请求头加 `Authorization: Bearer <token>`。
3. **认证过滤**：`JwtAuthenticationFilter` 解析并校验签名/有效期 → 按用户 ID 从数据库查询用户（含角色、权限）→ 校验 `status=1` 且 `tv == token_version` → 把权限码作为 `GrantedAuthority` 写入 `SecurityContext`。任何一步失败都不设置认证信息，受保护接口由 `RestAuthenticationEntryPoint` 返回 401。
4. **接口级权限校验**：Controller 方法上的 `@PreAuthorize("hasAuthority('reservation:audit')")` 等表达式由 Spring Security 6 的 `@EnableMethodSecurity` 生效，无权限返回 403 JSON。
5. **业务校验**：Service 层继续做数据归属校验（防水平越权，403）、状态流转合法性校验（409）、时间段冲突检测（409）。
6. **退出登录**：`POST /api/auth/logout` 把当前用户的 `token_version + 1` 写入数据库。旧 JWT 的 `tv` 与新版本不一致，之后携带旧 Token 调用任何接口都会被 Filter 判定为未认证并返回 **401**；JWT 本身未改动、不需要 Redis 黑名单。

> **权限实时生效**：Filter 每次请求都重新从数据库加载角色的权限集合，管理员修改某个角色的权限后，该角色用户**无需重新登录**即按新权限生效（已实测，见 `docs/test-report.txt`）。

---

## 5. RBAC 设计

### 5.1 角色列表

| 角色编码 | 角色名称 | 说明 | 演示账号 |
| --- | --- | --- | --- |
| `SUPER_ADMIN` | 超级管理员 | 拥有全部 32 项权限，管理系统用户、角色、权限及全部业务数据 | `admin / admin123` |
| `LAB_TEACHER` | 实验室老师 | 查询实验室/设备/预约单，审核预约（通过/驳回） | `teacher / teacher123` |
| `EQUIPMENT_ADMIN` | 设备管理员 | 维护实验室、设备的增删改查，办理预约单的领用与归还 | `keeper / keeper123` |
| `STUDENT` | 学生 | 查询实验室/设备，提交、修改、删除、取消自己的预约单 | `student / student123`、`student2 / student123` |

用户与角色是多对多关系（`sys_user_role`），一个用户可以同时拥有多个角色，登录后权限为所有角色权限的并集；新注册用户默认只分配 `STUDENT`。

### 5.2 「角色 × 权限」矩阵

共 32 项接口级权限，矩阵如下（✓ 表示该角色拥有此权限）：

| 模块 | 权限编码 | 说明 | 超级管理员 | 实验室老师 | 设备管理员 | 学生 |
| --- | --- | --- | :-: | :-: | :-: | :-: |
| 用户 | `user:list` | 用户列表 | ✓ | | | |
| 用户 | `user:view` | 用户详情 | ✓ | | | |
| 用户 | `user:create` | 新增用户 | ✓ | | | |
| 用户 | `user:update` | 修改用户 | ✓ | | | |
| 用户 | `user:delete` | 删除用户 | ✓ | | | |
| 用户 | `user:status` | 启用/禁用用户 | ✓ | | | |
| 用户 | `user:assign-role` | 给用户分配角色 | ✓ | | | |
| 角色 | `role:list` | 角色列表 | ✓ | | | |
| 角色 | `role:view` | 角色详情 | ✓ | | | |
| 角色 | `role:create` | 新增角色 | ✓ | | | |
| 角色 | `role:update` | 修改角色 | ✓ | | | |
| 角色 | `role:delete` | 删除角色 | ✓ | | | |
| 角色 | `role:assign-permission` | 给角色分配权限 | ✓ | | | |
| 实验室 | `lab:list` | 实验室列表 | ✓ | ✓ | ✓ | ✓ |
| 实验室 | `lab:view` | 实验室详情 | ✓ | ✓ | ✓ | ✓ |
| 实验室 | `lab:create` | 新增实验室 | ✓ | | | |
| 实验室 | `lab:update` | 修改实验室 | ✓ | | | |
| 实验室 | `lab:delete` | 删除实验室 | ✓ | | | |
| 设备 | `equipment:list` | 设备列表 | ✓ | ✓ | ✓ | ✓ |
| 设备 | `equipment:view` | 设备详情 | ✓ | ✓ | ✓ | ✓ |
| 设备 | `equipment:create` | 新增设备 | ✓ | | ✓ | |
| 设备 | `equipment:update` | 修改设备 | ✓ | | ✓ | |
| 设备 | `equipment:delete` | 删除设备 | ✓ | | ✓ | |
| 预约 | `reservation:list` | 预约单列表 | ✓ | ✓ | ✓ | ✓ |
| 预约 | `reservation:view` | 预约单详情 | ✓ | ✓ | ✓ | ✓ |
| 预约 | `reservation:create` | 提交预约 | ✓ | | | ✓ |
| 预约 | `reservation:update` | 修改本人待审核预约 | ✓ | | | ✓ |
| 预约 | `reservation:delete` | 删除本人待审核预约 | ✓ | | | ✓ |
| 预约 | `reservation:cancel` | 取消本人预约 | ✓ | | | ✓ |
| 预约 | `reservation:audit` | 审核预约 | ✓ | ✓ | | |
| 预约 | `reservation:use` | 办理设备领用 | ✓ | | ✓ | |
| 预约 | `reservation:complete` | 办理设备归还 | ✓ | | ✓ | |
| **合计** | | | **32** | **7** | **11** | **10** |

（矩阵数据存于 `sys_role_permission` 表，可通过管理接口或角色管理页面修改，不写死在代码中。）

### 5.3 权限在代码中的实现位置

| 环节 | 实现位置 | 说明 |
| --- | --- | --- |
| 权限加载 | `security/JwtAuthenticationFilter.java` | 每次请求根据 Token 查库加载用户的角色→权限，权限码写入 `SecurityContext` |
| 接口级拦截 | 各 Controller 方法上的 `@PreAuthorize("hasAuthority('xxx')")` | 如 `UserController`、`RoleController`、`LabController`、`EquipmentController`、`ReservationController`；`SecurityConfig` 开启 `@EnableMethodSecurity` |
| 未登录 401 | `security/RestAuthenticationEntryPoint.java` | 返回 `{"code":401,"message":"未登录或登录已失效，请重新登录","data":null}` |
| 无权限 403 | `security/RestAccessDeniedHandler.java`、`GlobalExceptionHandler#handleAccessDenied` | 统一 JSON，不返回堆栈 |
| 数据归属校验 | `ReservationServiceImpl#page / get / update / delete / cancel / checkOwner` | 无审核/领用/归还权限的用户列表被强制限定 `userId = 当前用户`；查看/修改/删除/取消他人预约单返回 403 |
| 状态流转校验 | `ReservationServiceImpl#audit / use / complete / cancel` | 仅允许 5.5 表中的合法跳转，其余返回 409 |
| 前端展示 | `frontend/src/store/auth.js`、`Layout.vue`、各业务页面 | 依据 `GET /api/auth/me` 返回的 `permissions` 控制菜单与按钮显示（仅用于演示体验，**不是安全边界**） |

### 5.4 权限实时生效与退出失效

- **权限实时生效**：管理端 `PUT /api/roles/{id}/permissions` 更新 `sys_role_permission`；由于 Filter 每次请求都重新查库加载权限，权限变更对已登录用户立即生效，无需重启服务。
- **退出登录失效**：`POST /api/auth/logout` 执行 `sys_user.token_version = token_version + 1`；旧 Token 中的 `tv` 与之不匹配，Filter 不设置认证信息，接口返回 401。
- **禁用用户**：`PATCH /api/users/{id}/status` 置 `status=0` 后，该用户登录返回 403"账号已被禁用"，已签发的 Token 也因 Filter 校验 `status=1` 而立即失效（401）。

### 5.5 预约单状态流转（跨角色业务流程）

| 当前状态 | 允许的操作 | 操作后状态 | 负责角色（所需权限） |
| --- | --- | --- | --- |
| `PENDING` 待审核 | 审核通过 | `APPROVED` 已通过 | 实验室老师（`reservation:audit`） |
| `PENDING` 待审核 | 审核驳回 | `REJECTED` 已驳回 | 实验室老师（`reservation:audit`） |
| `PENDING` 待审核 | 取消 | `CANCELLED` 已取消 | 申请人本人（`reservation:cancel`） |
| `PENDING` 待审核 | 修改 / 删除 | 状态不变 / 记录删除 | 申请人本人（`reservation:update` / `reservation:delete`） |
| `APPROVED` 已通过 | 办理领用 | `IN_USE` 使用中（设备 `AVAILABLE → IN_USE`） | 设备管理员（`reservation:use`） |
| `APPROVED` 已通过 | 取消 | `CANCELLED` 已取消 | 申请人本人（`reservation:cancel`） |
| `IN_USE` 使用中 | 办理归还 | `COMPLETED` 已完成（设备 `IN_USE → AVAILABLE`） | 设备管理员（`reservation:complete`） |
| `REJECTED` / `COMPLETED` / `CANCELLED` | 无（终态） | — | — |

提交预约时还会校验：开始时间必须晚于当前时间、结束时间晚于开始时间、设备不存在返回 404、设备维修中（`MAINTENANCE`）不可预约、同一设备与新时间段存在 `PENDING / APPROVED / IN_USE` 重叠预约时返回 409。任何不符合上表的操作都会在 Service 层被拒绝并返回 `409` 及明确的提示（如"当前状态[已通过]不允许审核，只有待审核的预约单可以审核"）。

---

## 6. 数据库设计

### 6.1 ER 图

![数据库 ER 图](docs/diagrams/er.png)

### 6.2 表清单与用途（共 8 张表：RBAC 5 张 + 业务 3 张）

| 表名 | 用途 | 关键字段 / 约束 |
| --- | --- | --- |
| `sys_user` | 用户表（登录账号） | 主键 `id`；`username` 唯一；`password` 存 BCrypt 哈希；`status` 启用/禁用；`token_version` 退出登录版本号；`created_at` / `updated_at` |
| `sys_role` | 角色表 | 主键 `id`；`code` 唯一（`SUPER_ADMIN` 等）；`name`、`description`；时间字段 |
| `sys_permission` | 权限表（接口/操作级） | 主键 `id`；`code` 唯一（如 `reservation:audit`）；`name`、`description` |
| `sys_user_role` | 用户-角色关联表（多对多） | 复合主键 `(user_id, role_id)`；外键分别指向 `sys_user`、`sys_role`（`ON DELETE CASCADE`） |
| `sys_role_permission` | 角色-权限关联表（多对多） | 复合主键 `(role_id, permission_id)`；外键分别指向 `sys_role`、`sys_permission`（`ON DELETE CASCADE`） |
| `lab` | 实验室表（业务实体 1） | 主键 `id`；`name` 唯一；`location`、`capacity`、`description`；时间字段 |
| `equipment` | 设备表（业务实体 2） | 主键 `id`；`code` 唯一；外键 `lab_id → lab.id`；`name`、`model`、`status`（`AVAILABLE / IN_USE / MAINTENANCE`）；时间字段 |
| `reservation` | 预约单表（业务实体 3） | 主键 `id`；外键 `user_id → sys_user.id`（申请人）、`equipment_id → equipment.id`、`lab_id → lab.id`（冗余，便于按实验室筛选）、`reviewer_id → sys_user.id`（审核人）；`start_time`、`end_time`、`purpose`、`status`、`review_comment`、`review_time`；时间字段 |

**实体关系**：`lab 1—N equipment`、`lab 1—N reservation`、`equipment 1—N reservation`、`sys_user 1—N reservation`（申请人 `user_id` 与审核人 `reviewer_id` 两次关联）、`sys_user N—M sys_role`、`sys_role N—M sys_permission`。

### 6.3 一键建库脚本

- 建表脚本：`backend/src/main/resources/db/schema.sql`（含 `CREATE DATABASE IF NOT EXISTS lab_reservation` 与 `USE lab_reservation`，可直接 `mysql -uroot -p1234 < schema.sql` 一键建库建表）
- 种子数据脚本：`backend/src/main/resources/db/data.sql`（演示账号、4 个角色、32 项权限、角色权限映射、3 个实验室、7 台设备、5 条预约单；全部 `INSERT IGNORE`，可重复执行）
- 应用启动时也会通过 `spring.sql.init.mode=always` 自动执行这两个脚本（数据源 URL 带 `createDatabaseIfNotExist=true`），因此**只需启动后端即可完成建库、建表、灌数据**，脚本幂等，重复启动不会报错。

---

## 7. 功能清单

### 7.1 按角色列出的已实现功能

| 角色 | 已实现功能 |
| --- | --- |
| 所有用户（含未登录） | 注册（用户名唯一性校验、密码 6-20 位且含字母与数字由后端校验、默认分配 `STUDENT` 角色）；登录（JWT，2 小时过期，失败统一提示）；退出登录（服务端使旧 Token 失效）；查看当前用户角色与权限（`/api/auth/me`）；修改个人昵称/邮箱（管理员接口）；查看实验室列表与详情；查看设备列表（按关键字/实验室/状态筛选、分页）与详情 |
| 学生 `STUDENT` | 提交预约（时间校验、维修设备不可预约、时间段冲突检测，生成 `PENDING`）；查看/分页/筛选**自己的**预约单（状态、设备、关键字）；修改、删除自己的待审核预约；取消自己的待审核/已通过预约；查看实验室与设备 |
| 实验室老师 `LAB_TEACHER` | 查看全部预约单（分页、状态/设备/关键字筛选）；审核预约：通过（`APPROVED`）、驳回（`REJECTED`）并填写审核意见；查看实验室、设备 |
| 设备管理员 `EQUIPMENT_ADMIN` | 实验室查询；设备增删改查（含状态维护）；查看全部预约单；办理设备领用（`APPROVED → IN_USE`，设备置为使用中）；办理设备归还（`IN_USE → COMPLETED`，设备恢复可用） |
| 超级管理员 `SUPER_ADMIN` | 用户管理：分页/关键字/状态查询、查看、新增、修改昵称邮箱、删除、禁用/启用、分配角色（支持多角色）；角色管理：分页/关键字查询、查看、新增、修改、删除、分配权限；权限字典查询；拥有上述全部业务接口权限（全部 32 项权限） |

### 7.2 未完成 / 已知问题（如实列出）

- **刷新令牌（Refresh Token）**：未实现，JWT 过期（2 小时）后需重新登录。
- **Redis**：任务书为可选项，本项目未启用；退出失效用 `sys_user.token_version` 实现，效果等价（旧 Token 调接口返回 401）。
- **注册增强**：未做邮箱/短信验证码与找回密码；密码规则由后端校验（6-20 位且同时含字母和数字）。
- **预约规则**：不支持周期性/跨天批量预约；领用与归还按演示流程即时办理，不强制校验实际时间窗。
- **并发冲突**：提交预约的"时间段重叠检查"为"先查后写"，极端并发下两笔相互冲突的预约可能同时写入（未加数据库唯一约束或分布式锁）。
- **前端**：仅为演示级（原生 CSS、无 UI 组件库、未做移动端适配），符合任务书"前端不做具体功能和技术要求"。
- **数据删除**：均为物理删除；删除用户/角色/实验室/设备/预约单均受外键或业务校验保护（有关联数据时返回 409）。
- **演示账号密码**：为方便现场演示均为 `xxx123` 形式，生产环境应改为强密码并关闭种子账号密码的公开说明。

---

## 8. 接口文档

- **Swagger UI**：启动后端后访问 `http://localhost:8080/swagger-ui.html`（OpenAPI JSON：`http://localhost:8080/v3/api-docs`）。点击右上角 **Authorize**，填入登录接口返回的 `token` 即可在线调试。
- **统一响应格式**：`{ "code": 200, "message": "success", "data": ... }`；分页返回 `{ "total": 0, "page": 0, "size": 10, "records": [] }`。
- **错误码约定**：`400` 参数/业务校验失败；`401` 未登录、Token 非法/过期/已退出；`403` 无接口权限、越权操作他人数据、账号被禁用；`404` 资源不存在；`405` 方法不支持；`409` 状态不允许 / 数据重复或冲突；`500` 服务器内部错误（不返回堆栈）。

### 接口列表（共 37 个）

**认证 `/api/auth`**

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | 公开 | 注册，默认分配 `STUDENT` 角色 |
| POST | `/api/auth/login` | 公开 | 登录，返回 JWT、有效期与用户角色/权限 |
| POST | `/api/auth/logout` | 已登录 | 退出登录，服务端使当前 Token 失效 |
| GET | `/api/auth/me` | 已登录 | 当前用户的角色与权限列表 |

**用户管理 `/api/users`**

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/users` | `user:list` | 分页查询，`page/size/keyword/status` |
| GET | `/api/users/{id}` | `user:view` | 用户详情 |
| POST | `/api/users` | `user:create` | 新增用户（可指定角色，默认 `STUDENT`） |
| PUT | `/api/users/{id}` | `user:update` | 修改昵称、邮箱 |
| DELETE | `/api/users/{id}` | `user:delete` | 删除用户（有预约记录时返回 409） |
| PATCH | `/api/users/{id}/status` | `user:status` | 启用/禁用（`{"status":0/1}`） |
| PUT | `/api/users/{id}/roles` | `user:assign-role` | 分配角色（`{"roleIds":[...]}`） |

**角色管理 `/api/roles` 与权限字典 `/api/permissions`**

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/roles` | `role:list` | 分页查询，`page/size/keyword` |
| GET | `/api/roles/{id}` | `role:view` | 角色详情（含权限列表） |
| POST | `/api/roles` | `role:create` | 新增角色（可同时指定权限） |
| PUT | `/api/roles/{id}` | `role:update` | 修改名称、描述 |
| DELETE | `/api/roles/{id}` | `role:delete` | 删除角色（有用户或内置 `SUPER_ADMIN` 时拒绝） |
| PUT | `/api/roles/{id}/permissions` | `role:assign-permission` | 分配权限（`{"permissionIds":[...]}`），立即生效 |
| GET | `/api/permissions` | `role:list/view/assign-permission` 之一 | 查询全部权限（可按关键字筛选） |

**实验室 `/api/labs`**

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/labs` | `lab:list` | 分页查询，`page/size/keyword` |
| GET | `/api/labs/{id}` | `lab:view` | 实验室详情 |
| POST | `/api/labs` | `lab:create` | 新增实验室 |
| PUT | `/api/labs/{id}` | `lab:update` | 修改实验室 |
| DELETE | `/api/labs/{id}` | `lab:delete` | 删除实验室（下有设备/预约时返回 409） |

**设备 `/api/equipments`**

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/equipments` | `equipment:list` | 分页查询，`page/size/keyword/labId/status` |
| GET | `/api/equipments/{id}` | `equipment:view` | 设备详情 |
| POST | `/api/equipments` | `equipment:create` | 新增设备 |
| PUT | `/api/equipments/{id}` | `equipment:update` | 修改设备（使用中的设备不能改状态） |
| DELETE | `/api/equipments/{id}` | `equipment:delete` | 删除设备（有预约记录时返回 409） |

**预约单 `/api/reservations`**

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/reservations` | `reservation:list` | 分页查询，`page/size/status/equipmentId/keyword`；普通用户仅返回自己的预约单 |
| GET | `/api/reservations/{id}` | `reservation:view` | 详情（非本人且非审核/设备管理员返回 403） |
| POST | `/api/reservations` | `reservation:create` | 提交预约，生成 `PENDING`（时间校验、维修设备、时间段冲突） |
| PUT | `/api/reservations/{id}` | `reservation:update` | 修改本人待审核预约 |
| DELETE | `/api/reservations/{id}` | `reservation:delete` | 删除本人待审核预约 |
| POST | `/api/reservations/{id}/cancel` | `reservation:cancel` | 取消本人预约（`PENDING/APPROVED → CANCELLED`） |
| POST | `/api/reservations/{id}/audit` | `reservation:audit` | 审核（`{"approved":true/false,"comment":"..."}`，`PENDING → APPROVED/REJECTED`） |
| POST | `/api/reservations/{id}/use` | `reservation:use` | 设备领用（`APPROVED → IN_USE`） |
| POST | `/api/reservations/{id}/complete` | `reservation:complete` | 设备归还（`IN_USE → COMPLETED`） |

> 请求体字段、校验规则与示例见 Swagger UI；日期时间统一格式 `yyyy-MM-dd HH:mm:ss`。

---

## 9. 本地运行步骤

### 9.1 环境要求

| 软件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 17 或以上 | 已验证 OpenJDK 24.0.1 |
| Maven | 3.9.x | 已验证 3.9.9 |
| MySQL | 8.x | 需已启动在 `localhost:3306`，默认账号 `root / 1234` |
| Node.js | 18 或以上（含 npm） | 已验证 Node 22.23.4 / npm 10.9.9 |

### 9.2 建库（二选一）

**方式 A（推荐，自动）**：无需手工建库——直接启动后端（见 9.3），应用会自动创建 `lab_reservation` 库、8 张表和种子数据（脚本幂等，重复启动不报错）。若本机 MySQL 账号不是 `root/1234`，用环境变量覆盖：

```bash
# Windows PowerShell
$env:DB_USERNAME="root"; $env:DB_PASSWORD="你的密码"
# macOS / Linux
export DB_USERNAME=root DB_PASSWORD=你的密码
```

**方式 B（手工，一键执行）**：

```bash
cd backend/src/main/resources/db
mysql -uroot -p1234 --default-character-set=utf8mb4 < schema.sql
mysql -uroot -p1234 --default-character-set=utf8mb4 < data.sql
```

### 9.3 启动后端（端口 8080）

```bash
cd backend
mvn spring-boot:run
# 或打包后运行：
mvn -DskipTests package
java -jar target/lab-reservation.jar
```

看到 `Started LabReservationApplication in ... seconds` 即启动成功。默认数据库账号密码为 `root/1234`（可在 `backend/src/main/resources/application.properties` 修改 `spring.datasource.username/password` 或使用上面的环境变量）。

### 9.4 启动前端（端口 5173）

```bash
cd frontend
npm install
npm run dev
```

浏览器打开 `http://localhost:5173`，使用第 10 节的演示账号登录。

### 9.5 接口文档

浏览器打开 `http://localhost:8080/swagger-ui.html`。

### 9.6 自测脚本（可选）

```bash
# 需在干净的初始种子数据上运行
python scripts/api_test.py     # 105 项接口全链路自测，结果见 docs/test-report.txt
```

---

## 10. 演示账号

| 角色 | 用户名 | 密码 | 昵称 | 说明 |
| --- | --- | --- | --- | --- |
| 超级管理员 `SUPER_ADMIN` | `admin` | `admin123` | 系统管理员 | 用户、角色、权限管理与全部业务操作 |
| 实验室老师 `LAB_TEACHER` | `teacher` | `teacher123` | 王老师 | 审核预约 |
| 设备管理员 `EQUIPMENT_ADMIN` | `keeper` | `keeper123` | 李工 | 设备管理、领用、归还 |
| 学生 `STUDENT` | `student` | `student123` | 张三 | 提交/取消/查看自己的预约 |
| 学生 `STUDENT` | `student2` | `student123` | 李四 | 用于演示"学生不能查看/操作他人的预约单" |

数据库 `sys_user.password` 均为 BCrypt 哈希（`$2a$10$...`），不可逆；任何接口都不会返回 `password` 字段。另可通过注册页面创建新学生账号（注册时密码需 6-20 位且同时含字母和数字）。

种子数据还包含：4 个角色、32 项权限、3 个实验室（人工智能实验室 / 计算机网络实验室 / 嵌入式系统实验室）、7 台设备、5 条预约单（覆盖 待审核、已通过、使用中、已完成 四种状态，其中 1 条属于 `student2` 用于演示越权拦截）。

---

## 11. 第三方代码声明

本项目**未使用**任何全栈后台脚手架（如 RuoYi、JeecgBoot、Pig 等），登录认证、RBAC 权限、业务代码均为自行编写，未复制其他项目源码。仅使用了以下开源框架与库（通过 Maven / npm 依赖引入，版本见第 3 节）：

| 名称 | 用途 |
| --- | --- |
| Spring Boot、Spring Web、Spring Security、Spring Data JPA（Hibernate）、Spring Validation | 后端框架、安全认证、ORM、参数校验 |
| jjwt（jjwt-api / jjwt-impl / jjwt-jackson） | JWT 签发与解析 |
| springdoc-openapi-starter-webmvc-ui | Swagger / OpenAPI 接口文档 |
| mysql-connector-j | MySQL JDBC 驱动 |
| Vue 3、vue-router、Vite、@vitejs/plugin-vue | 前端框架、路由、开发与构建工具 |
| Jackson、HikariCP、SLF4J/Logback | 随 Spring Boot 引入的 JSON、连接池、日志组件 |

---

## 12. AI 使用说明与核心提示词

- **使用的 AI 工具**：WorkBuddy（AI 编程助手，模型 DeepSeek-V4.1-Flash）。
- **用在哪些模块**：需求与数据库设计草稿、后端 8 张表的建表/种子脚本、后端各分层代码（认证、JWT、RBAC、业务、全局异常、统一返回）、Vue 3 前端页面、接口自测脚本、README 与配套图示。
- **核心提示词原文**及对应的代码文件、本人做的修改，见 **[docs/prompts.md](docs/prompts.md)**。
- **说明**：所有 AI 生成代码均经作者在本地环境实际运行、联调与 105 项接口自测（`docs/test-report.txt`）核对后提交；架构选择、角色权限矩阵、状态机规则由作者确定，AI 负责按其实现。

---

## 附：目录与文档索引

| 路径 | 内容 |
| --- | --- |
| `backend/` | Spring Boot 3 后端源码与 SQL 脚本 |
| `frontend/` | Vue 3 前端源码 |
| `docs/diagrams/` | 系统架构图、请求与权限校验流程图、ER 图 |
| `docs/screenshots/` | 运行界面截图（登录、预约流转、设备/实验室/用户/角色管理、Swagger） |
| `docs/prompts.md` | AI 提示词原文、对应文件与修改记录 |
| `docs/test-report.txt` | 105 项接口全链路自测日志（全部 PASS） |
| `scripts/api_test.py` | 接口自测脚本（requests + 断言） |
| `scripts/ui_test.py` | Playwright 前端全流程验证与截图脚本 |
