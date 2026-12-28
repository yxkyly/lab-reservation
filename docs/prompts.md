# AI 使用说明与核心提示词

> 本文档为 README 第 12 节的详细展开，如实说明本项目使用 AI 工具的情况，并列出生成核心代码的提示词原文、对应文件以及生成后所做的核对与修改。

## 一、使用的 AI 工具与使用范围

| 项 | 内容 |
| --- | --- |
| AI 工具 | WorkBuddy（AI 编程助手） |
| 使用模型 | DeepSeek-V4.1-Flash |
| 使用方式 | 由作者给出任务书要求、业务题目、角色与权限设计、状态流转规则后，让 AI 生成脚手架、代码与文档草稿；作者在本地实际运行、联调并用自测脚本验证后定稿 |
| 涉及模块 | 后端全部模块（认证、RBAC、业务、公共组件、Swagger）、数据库脚本、Vue 3 前端、测试脚本、README 及配套图示 |

使用边界：**业务题目、4 个角色与 32 项权限矩阵、预约单状态流转规则、数据库表设计思路均先由作者确定**，AI 按上述设计生成实现；AI 不负责最终结论，所有代码均经本机运行与 105 项接口自测（见 `docs/test-report.txt`）确认后才提交。

---

## 二、核心提示词原文与对应文件

### 1. 项目骨架与配置

- **对应文件**：`backend/pom.xml`、`backend/src/main/resources/application.properties`、`backend/src/main/java/com/wzu/labreserve/LabReservationApplication.java`
- **提示词原文**：

```text
用 Maven 为「高校实验室设备预约与审批系统」搭建 Spring Boot 3.5 后端骨架。要求：
1) parent 使用 spring-boot-starter-parent 3.5.16，java.version=17；
2) 依赖：spring-boot-starter-web、spring-boot-starter-security、spring-boot-starter-validation、spring-boot-starter-data-jpa、mysql-connector-j(runtime)、jjwt-api/impl/jackson 0.12.6、springdoc-openapi-starter-webmvc-ui 2.8.17；
3) MySQL 数据源连接 localhost:3306/lab_reservation，URL 带 createDatabaseIfNotExist=true、allowPublicKeyRetrieval=true、useSSL=false、serverTimezone=Asia/Shanghai；JPA ddl-auto=none；
4) 启动时自动执行 classpath:db/schema.sql 与 classpath:db/data.sql（spring.sql.init.mode=always）；
5) JWT 密钥与有效期(2 小时)写在配置里，包名为 com.wzu.labreserve。
```

- **生成后本人做的修改**：
  - 数据库账号密码改为 `${DB_USERNAME:root}` / `${DB_PASSWORD:1234}` 占位，方便在答辩机/本机之间切换；
  - 关闭 `spring.jpa.open-in-view`、补充 `logging.level` 降噪；
  - 在 `schema.sql` 头部增加 `CREATE DATABASE IF NOT EXISTS` 与 `USE`，在 `data.sql` 头部增加 `USE`，使两个脚本脱离应用也能一键执行。

### 2. 数据库脚本（8 张表 + 种子数据）

- **对应文件**：`backend/src/main/resources/db/schema.sql`、`backend/src/main/resources/db/data.sql`
- **提示词原文**：

```text
为「高校实验室设备预约与审批系统」设计 MySQL 8 建表脚本与种子数据脚本（InnoDB、utf8mb4）。
RBAC 5 张表：sys_user(id, username 唯一, password, nickname, email, status 1/0, token_version, created_at, updated_at)、sys_role(id, code 唯一, name, description, 时间字段)、sys_permission(id, code 唯一, name, description, 时间字段)、sys_user_role(user_id, role_id 复合主键+外键+级联删除, created_at)、sys_role_permission(role_id, permission_id 复合主键+外键+级联删除, created_at)。
业务 3 张表：lab(id, name 唯一, location, capacity, description, 时间字段)、equipment(id, lab_id 外键→lab.id, code 唯一, name, model, status 默认 AVAILABLE, 时间字段)、reservation(id, user_id 外键→sys_user.id, equipment_id 外键→equipment.id, lab_id 外键→lab.id 冗余字段, start_time, end_time, purpose, status 默认 PENDING, reviewer_id 外键→sys_user.id, review_comment, review_time, created_at, updated_at)。
种子数据：4 个角色（SUPER_ADMIN、LAB_TEACHER、EQUIPMENT_ADMIN、STUDENT）；接口级权限码按「模块:操作」命名，共 32 项（user:*/role:*/lab:*/equipment:*/reservation:list/view/create/update/delete/cancel/audit/use/complete）；按角色分配权限（学生 10 项、老师 7 项、设备管理员 11 项、超管 32 项）；演示账号 admin/teacher/keeper/student/student2（密码 admin123 等，存 BCrypt 哈希），每个角色至少 1 个；3 个实验室、7 台设备、5 条覆盖待审核/已通过/使用中/已完成状态的预约单。所有 INSERT 用 INSERT IGNORE，脚本可重复执行。
```

- **生成后本人做的修改**：
  - 四个演示密码的 BCrypt 哈希由本人用 `bcrypt` 库生成后替换；
  - 额外加入 `student2` 及其一条待审核预约，用于演示"学生不能操作他人预约单"；
  - 调整设备状态与预约单状态使其一一对应（如"深度学习工作站"为 `IN_USE`，对应预约单 3 为 `IN_USE`）；
  - 修正注释中的表数量（8 张：RBAC 5 张 + 业务 3 张）。

### 3. 认证模块（注册 / 登录 / 退出 / 当前用户）

- **对应文件**：`security/JwtUtil.java`、`security/JwtAuthenticationFilter.java`、`security/RestAuthenticationEntryPoint.java`、`security/RestAccessDeniedHandler.java`、`security/SecurityUtils.java`、`config/SecurityConfig.java`、`controller/AuthController.java`、`service/AuthService.java`、`service/impl/AuthServiceImpl.java`、`dto/AuthDtos.java`、`vo/AuthVos.java`
- **提示词原文**：

```text
用 Spring Security 6 + jjwt 0.12.6 实现无状态 JWT 认证：
1) POST /api/auth/register：用户名 4-20 位字母数字下划线且唯一（重复返回 409）；密码 6-20 位且必须同时包含字母和数字，用 @Pattern 在后端校验；BCrypt 加密存储；新用户默认分配 STUDENT 角色；返回 RegisterVO 且不包含密码字段；昵称为空时用用户名。
2) POST /api/auth/login：用户名不存在或密码错误统一返回 401「用户名或密码错误」；账号被禁用返回 403；成功返回 token、tokenType=Bearer、expiresIn(秒)、用户 id/username/nickname/roles/permissions。
3) JWT 载荷包含 sub=用户ID、username、tv=token_version、exp（2 小时），HS512 签名；JwtAuthenticationFilter 每次请求验签并查库：用户存在、status=1、tv 等于数据库 token_version 才认证成功；把角色写成 ROLE_xxx、权限码写成权限名放入 GrantedAuthority，并写入 SecurityContext；任何校验失败都不设置认证信息。
4) POST /api/auth/logout：服务端让当前 Token 失效——把该用户 token_version + 1 写入数据库，旧 Token 再访问任何接口必须返回 401。
5) GET /api/auth/me：返回当前登录用户的角色和权限列表（排序去重）。
6) SecurityConfig：禁用 csrf、formLogin、httpBasic，STATELESS；放行 /api/auth/login、/api/auth/register、/v3/api-docs/**、/swagger-ui/**、/swagger-ui.html、/error；其余接口需认证；配置 CORS 允许 http://localhost:* 与 http://127.0.0.1:*；401/403 返回 JSON {code,message,data}。
```

- **生成后本人做的修改**：
  - Token 失效方案对比后选择 `token_version` 版本号（放弃内存黑名单：重启后仍生效、无需 Redis）；
  - 统一 401/403 提示文案；登录成功返回的 roles/permissions 用 TreeSet 排序；
  - 登录时先校验密码再校验是否禁用，避免用户名不存在与密码错误提示不一致。

### 4. RBAC 管理模块（用户 / 角色 / 权限）

- **对应文件**：`controller/UserController.java`、`RoleController.java`、`PermissionController.java`；`service/UserService.java`、`RoleService.java` 及 impl；`repository/UserRepository.java`、`RoleRepository.java`、`PermissionRepository.java`；`entity/User.java`、`Role.java`、`Permission.java`；`dto/UserDtos.java`、`RoleDtos.java`；`vo/UserVos.java`、`RoleVos.java`
- **提示词原文**：

```text
在 RBAC 五表模型上实现管理接口，每个接口方法都用 @PreAuthorize("hasAuthority('权限码')") 做接口级权限校验：
用户管理：GET /api/users（分页 page/size + keyword(username/nickname) + status 筛选，返回 PageResult{total,page,size,records}，每条含角色编码列表，不含密码）、GET /api/users/{id}、POST /api/users（新增，密码同样校验、角色不选默认 STUDENT）、PUT /api/users/{id}（改 nickname/email）、DELETE /api/users/{id}、PATCH /api/users/{id}/status（body {status:0|1}）、PUT /api/users/{id}/roles（body {roleIds:[...]}，支持多角色）。
角色管理：GET /api/roles（分页 + keyword）、GET /api/roles/{id}（带权限列表）、POST /api/roles（code 格式 ^[A-Z][A-Z0-9_]{1,29}$，code 唯一）、PUT /api/roles/{id}、DELETE /api/roles/{id}、PUT /api/roles/{id}/permissions（body {permissionIds:[...]}，修改后立即生效）；GET /api/permissions 返回全部权限供分配。
保护规则：不能删除/禁用/修改当前登录用户自身；不能删除内置 SUPER_ADMIN；角色下还有用户时删除返回 409；引用了不存在的角色/权限 ID 返回 400。
使用 DTO/VO，不把实体直接返回前端。
```

- **生成后本人做的修改**：
  - 统一权限码命名（共 32 项）并逐项核对 Controller 的 `@PreAuthorize` 与数据库 `sys_permission` 一致；
  - 删除角色/用户的冲突提示改为明确中文（"该角色下还有用户，无法删除…"、"该用户存在预约记录，无法删除"）；
  - 用户列表分页查询不抓取角色集合、在事务内映射 VO，避免多对多分页告警。

### 5. 业务模块（实验室 / 设备 / 预约单 + 状态流转）

- **对应文件**：`controller/LabController.java`、`EquipmentController.java`、`ReservationController.java`；`service/LabService.java`、`EquipmentService.java`、`ReservationService.java` 及 impl；`repository/LabRepository.java`、`EquipmentRepository.java`、`ReservationRepository.java`；`entity/Lab.java`、`Equipment.java`、`Reservation.java`；`dto/LabDtos.java`、`EquipmentDtos.java`、`ReservationDtos.java`；`vo/LabVos.java`、`EquipmentVos.java`、`ReservationVos.java`
- **提示词原文**：

```text
实现三个业务实体的完整增删改查与预约单状态流转：
1) 实验室：分页+关键字查询、详情、新增、修改、删除（下有设备或预约记录时 409），名称唯一。
2) 设备：分页查询支持 keyword(名称/编号)、labId、status 筛选；新增/修改校验 lab 存在、code 唯一；删除时有预约记录则 409；设备状态 AVAILABLE/IN_USE/MAINTENANCE，处于 IN_USE 时不允许手工修改状态。
3) 预约单：
   - 分页查询支持 status、equipmentId、keyword（用途/设备名/设备编号/申请人用户名昵称）筛选，按 id 倒序；没有审核/领用/归还权限（reservation:audit/use/complete）的普通用户，查询强制限定 user_id=当前用户；详情/修改/删除/取消只允许本人操作，否则 403；
   - 提交预约：校验设备存在(404)、维修中不可预约(409)、开始时间晚于当前时间、结束时间晚于开始时间(400)、同一设备与 PENDING/APPROVED/IN_USE 预约时间段重叠则 409；成功后 status=PENDING；
   - 修改/删除仅限本人且 PENDING，否则 403/409；
   - 取消：本人且 PENDING 或 APPROVED → CANCELLED；
   - 审核（reservation:audit）：仅 PENDING → APPROVED 或 REJECTED，记录 reviewer_id、review_comment、review_time；
   - 领用（reservation:use）：仅 APPROVED → IN_USE，要求设备状态 AVAILABLE 并同步置为 IN_USE；
   - 归还（reservation:complete）：仅 IN_USE → COMPLETED，设备恢复 AVAILABLE；
   - 非法状态跳转一律 409，提示带中文状态名（如「当前状态[已通过]不允许审核，只有待审核的预约单可以审核」）；
   - 返回 VO 包含申请人姓名、设备名称编号、实验室名称、状态中文 statusText、审核人姓名等。
```

- **生成后本人做的修改**：
  - 列表返回中的"申请人/设备/实验室/审核人"名称采用批量 `findAllById` 映射，避免逐条查询；
  - 设备 `IN_USE` 时锁定状态修改，前端同步给出说明；
  - 在 `reservation` 增加冗余 `lab_id` 字段，支持按实验室筛选/展示；
  - 把越权提示细化为"只能修改/删除/取消自己的预约单"等具体文案。

### 6. 统一返回、全局异常处理与接口文档

- **对应文件**：`common/Result.java`、`common/PageResult.java`、`common/BusinessException.java`、`common/GlobalExceptionHandler.java`、`config/JacksonConfig.java`、`config/OpenApiConfig.java`
- **提示词原文**：

```text
1) 统一返回结构 Result{code,message,data}（成功 code=200,message="success"）与分页 PageResult{total,page,size,records}；
2) @RestControllerAdvice 全局异常处理：BusinessException 按携带的 HttpStatus 返回；MethodArgumentNotValidException/BindException/ConstraintViolationException 返回 400 及第一条校验提示；HttpMessageNotReadableException 返回 400（提示日期格式 yyyy-MM-dd HH:mm:ss）；缺参/类型不匹配 400；HttpRequestMethodNotSupportedException 405；NoResourceFoundException 404；AccessDeniedException 403；DataIntegrityViolationException 409；其余 Exception 记录日志并返回 500「服务器内部错误」，不得返回 Java 堆栈；
3) 配置 Jackson 把 LocalDateTime 统一序列化/反序列化为 yyyy-MM-dd HH:mm:ss；
4) 配置 springdoc：标题「高校实验室设备预约与审批系统 API」、版本 1.0.0、Bearer JWT 安全方案。
```

- **生成后本人做的修改**：
  - 调整 JSON 解析失败与数据冲突的提示文案；
  - 为 405 提示带上不支持的 method；
  - 在 Swagger 中确认所有接口均已按 controller 的 @Tag/@Operation 分组显示。

### 7. 前端（Vue 3 + Vite，演示用）

- **对应文件**：`frontend/package.json`、`vite.config.js`、`index.html`、`src/main.js`、`src/App.vue`、`src/style.css`、`src/api/http.js`、`src/store/auth.js`、`src/router/index.js`、`src/views/*.vue`（Login、Register、Layout、Reservations、Equipments、Labs、Users、Roles、Profile）
- **提示词原文**：

```text
用 Vue 3 + Vite + vue-router（hash 模式）+ 原生 fetch（不引入 UI 组件库）写演示前端：
1) vite.config.js 端口 5173，代理 /api → http://localhost:8080；
2) http.js 统一封装：自动带 Authorization: Bearer token，解包 {code,message,data}，401 时清除 token 并跳转登录页，非 200 抛出后端 message；
3) 路由守卫：未登录跳 /login；登录后调 /api/auth/me 获取角色与权限；按权限显示左侧菜单与按钮；
4) 页面：登录页（附演示账号提示）、注册页；布局页（侧边栏菜单 + 顶部标题 + 退出登录）；预约管理（状态/关键字筛选、分页、提交/编辑弹窗、通过/驳回审核弹窗、领用、归还、取消、删除）；设备管理（筛选、分页、新增/编辑弹窗、删除）；实验室管理；用户管理（新增、编辑、分配角色、禁用/启用、删除）；角色管理（新增、编辑、分配权限按模块分组的复选框、删除）；我的权限（展示 roles 与 permissions）。
5) 状态用彩色标签区分，时间选择用 datetime-local，提交时转换为 yyyy-MM-dd HH:mm:ss。
```

- **生成后本人做的修改**：
  - 联调时修正 `datetime-local` 值与后端时间格式的转换（补 `:00` 秒）；
  - 角色权限弹窗按"用户管理/角色管理/实验室/设备/预约单"分组显示，方便演示；
  - 预约页对无可操作权限的行显示"—"，设备编辑对 `IN_USE` 锁定状态；
  - 增加 `public/favicon.svg` 消除控制台 404；调整部分文案与样式使其更适合投影演示。

### 8. 测试、图示与文档

- **对应文件**：`scripts/api_test.py`、`scripts/ui_test.py`、`docs/test-report.txt`、`docs/prompts.md`、`README.md`、`docs/diagrams/*.png`、`docs/screenshots/*.png`
- **提示词原文**：

```text
1) 编写接口全链路自测脚本（Python requests）：覆盖注册校验（重复用户名 409、密码规则 400、默认 STUDENT）、登录失败统一提示、禁用账号、退出后旧 Token 返回 401、未带/非法 Token 401、各角色越权调用返回 403、学生查看/修改/删除/取消他人预约 403、列表只返回本人、分页与状态/关键字筛选、时间段重叠 409、过期/倒挂时间 400、维修设备不可预约、完整状态流转（提交→审核→领用→归还/驳回/取消）以及所有非法跳转 409、管理员新增用户/分配角色/禁用启用/删除保护、角色增删改与分配权限后权限即时生效（给学生加 lab:create 可调接口、收回后 403）、实验室与设备 CRUD 及关联删除保护、404/405、参数校验 400；输出 PASS/FAIL 并统计。
2) 用 Playwright（本机 Edge 通道）跑真实浏览器流程并截图：学生提交预约 → 老师审核 → 设备管理员领用/归还 → 管理员查看用户/角色/权限 → 我的权限页 → Swagger 页；统计 console error 与 pageerror。
3) 按任务书要求的 12 个章节编写 README，并生成系统架构图、请求与权限校验流程图、ER 图三张 PNG。
```

- **生成后本人做的修改**：
  - 按本机环境配置 JDK 路径、MySQL 地址与 Edge 通道；
  - 测试前后重置数据库（DROP DATABASE 后由应用自动重建），保证交付的演示数据为初始状态；
  - 根据实测结果修正 README 中的表数量（8 张）、权限数量（32 项）与权限矩阵勾选项；
  - 人工检查了三张图并修正文字溢出、连线遮挡表体等问题。

---

## 三、本人对 AI 生成内容的核对与验证（汇总）

1. **设计先行**：题目、目标用户、4 个角色与 32 项权限矩阵、预约单 6 种状态及合法跳转、8 张表结构为本人确定后交由 AI 实现。
2. **逐项核对**：逐个 Controller 方法核对 `@PreAuthorize` 权限码与数据库种子数据一致；核对所有返回 VO 不包含 `password` 字段。
3. **实测验证**：本机安装配置 JDK、Maven、MySQL 8 后实际启动前后端；`scripts/api_test.py` 105 项断言全部通过（`docs/test-report.txt`）；Playwright 走通学生→老师→设备管理员→管理员完整流程，浏览器控制台无业务报错。
4. **踩坑与修正（均为本人验证时发现并改代码）**：
   - 启动脚本时 `schema.sql` / `data.sql` 缺少 `CREATE DATABASE` / `USE` 导致手工执行第二个脚本报"未选择数据库"，已补齐并重测；
   - Hibernate 分页抓取多对多集合会退化为内存分页，改为分页查询不抓取角色、事务内惰性加载映射 VO；
   - 预约时间参数用 `LocalDateTime` 时默认 Jackson 格式不是 `yyyy-MM-dd HH:mm:ss`，增加 `JacksonConfig` 后与前端 `datetime-local` 联调通过；
   - `data.sql` 的 `INSERT IGNORE` 保证了重启不重复插入，实测二次启动无报错；
   - 修正图示与文字中的表数量笔误（8 张表而非 9 张）。
5. **合规性**：未使用任何全栈脚手架，未复制其他项目源码；第三方库均为 Maven/npm 公开依赖，已在 README 第 11 节声明。
