# 寻物雷达 · AI 交接说明

> 更新时间：2026-12-03  
> 仓库：`https://github.com/arcofz/-`（public）  
> 基线：`18accf3`（含 PR #4 认领完整性合并）  
> 交接文档提交：`6728397 docs: add AI handoff guide`  
> 适用对象：接手继续开发、联调、答辩材料或部署的 AI / 开发者

> 下文记录 `18accf3` 基线。图像匹配已更新为SiliconFlow Qwen3-VL 直接比图评分，相关启动方式和契约见 [README.md](README.md) 与 [docs/api.md](docs/api.md#图像匹配)。

> 当前演示版在 `/assistant` 合并文字、照片和功能问答入口。后台地点排行按未删除的寻物和招领帖子总数统计。Windows 启动脚本和 14 条带图演示数据在 [demo/windows](demo/windows/README.md)。

## 0. 给下一个 AI 的启动提示

你接手的是一个已经能跑通的校园失物招领全栈项目。先读：

1. 本文件
2. `README.md`（启动、演示账号、目录）
3. `docs/api.md`（已确认的前后端契约）
4. `database/schema.sql`（9 张表）
5. `backend/src/main/java/com/xunwu/leida/service/`（业务规则）
6. `frontend/src/views/` 和 `frontend/src/styles.css`（页面与视觉）

不要提交任何真实 API Key。仓库是 public，`backend/application-local.yml`、`frontend/.env.local` 都被 `.gitignore` 忽略。

## 1. 项目概览

- 名称：寻物雷达 —— 校园失物智能匹配与认领平台
- 课程：数据库课程设计
- 目标：发布失物/拾物 → 规则匹配 → 站内通知 → 认领审核 → 交接归档
- 角色：游客、学生、管理员
- 核心表：8 张业务表 + `messages` 聊天表，共 9 张

## 2. 当前完成度

已完成并验证：

- 注册、登录、JWT、角色权限、管理员初始化
- 失物/拾物发布、编辑、软删除、图片上传、关键词搜索、分类/地点/专区筛选
- 规则匹配 Top 5、匹配理由、确认/拒绝（仅失主/管理员）
- 认领提交、我的认领（发起 + 收到）、审核通过、驳回理由
- 认领状态校验、行级锁、防重复审核、部分唯一索引（PR #4）
- 交接补登记、交接详情权限
- 站内通知、已读
- 学生卡专区、学生认证、专区发布/筛选
- AI 图片关键词提取（SiliconFlow Qwen3-VL），失败回退本地关键词
- 擦亮（24h 限一次）、定时清理 + 后台手动清理
- 高遗失地点排行
- 后台分类/地点增删改、用户角色/学生认证
- 前端视觉系统（米白 + 墨绿 + 衬线标题 + 圆角卡片）
- 演示数据：4 个账号、7 条图文一致物品、1 条聊天

未实现 / 部分实现：

- 图片向量 `image_embedding` / pgvector 检索未实现；当前 AI 只提取文本关键词
- 匹配理由是规则生成，不是大模型生成
- 聊天是 REST 轮询（5 秒），不是 WebSocket
- 后台用户可以改角色/认证，但没有删除用户
- 前端没有自动化测试；后端只有 31 个单元测试
- 学生卡认证只有管理员开关 + 注册时填卡号，没有独立的证件上传/审核页
- 答辩 PPT 仍可能写“8 张表”“一期不做图片识别/聊天”，与当前代码不完全一致，答辩前要同步

## 3. 技术栈

- 前端：Vue 3、Vite 5、Element Plus、Pinia、Axios
- 后端：Java 21、Spring Boot 3.3.5、MyBatis 3.0.3、JWT（jjwt 0.12.6）
- 数据库：PostgreSQL（当前机器 17.11；README 写 16，SQL 兼容）
- 构建：Maven 3.9+、npm
- AI：OpenAI 兼容 Chat Completions 视觉模型；当前验证 SiliconFlow
  - base-url：`https://api.siliconflow.cn/v1`
  - model：`Qwen/Qwen3-VL-30B-A3B-Instruct`

## 4. 目录结构

```text
xunwu-leida/
├─ backend/
│  ├─ src/main/java/com/xunwu/leida/
│  │  ├─ controller/      # 12 个控制器
│  │  ├─ service/         # 业务规则、AI、清理任务
│  │  ├─ mapper/          # MyBatis 接口
│  │  ├─ security/        # JWT、拦截器、UserContext、密码
│  │  ├─ dto/ entity/ config/ common/ util/
│  │  └─ scripts/setup_local.py
│  ├─ src/main/resources/application.yml
│  └─ src/test/java/      # 31 个后端测试
├─ frontend/
│  └─ src/
│     ├─ views/           # 11 个页面
│     ├─ components/      # ItemCard、BrandLogo、StatusTag
│     ├─ api/             # 按模块封装
│     ├─ mocks/           # VITE_USE_MOCK 演示数据
│     ├─ router/ stores/ constants/ utils/
│     └─ styles.css       # 全局视觉系统
├─ database/
│  ├─ schema.sql
│  ├─ seed.sql
│  ├─ demo_data.sql
│  └─ migrations/
├─ docs/api.md
├─ docs/test-cases.md
├─ README.md
└─ AI_HANDOFF.md
```

## 5. 本地启动

### 5.1 数据库

```bash
createdb xunwu_leida
psql -d xunwu_leida -f database/schema.sql
psql -d xunwu_leida -f database/seed.sql
psql -d xunwu_leida -f database/demo_data.sql   # 可选，演示账号/物品
```

已有旧库时执行：

```bash
psql -d xunwu_leida -f database/migrations/20261124_add_item_image_and_claim_reason.sql
psql -d xunwu_leida -f database/migrations/20261201_full_features.sql
psql -d xunwu_leida -f database/migrations/20261202_claim_integrity.sql
```

### 5.2 后端

```bash
cd backend
AI_API_KEY=<key> python scripts/setup_local.py
# 或手动复制 application-local.example.yml 为 application-local.yml
mvn spring-boot:run
```

- 健康检查：`GET http://localhost:8080/api/health`
- 首次启动无管理员时，会按 `app.admin.init-*` 创建
- AI 不配置 Key 时回退本地关键词，不影响 MVP

当前机器特有：

- PostgreSQL 在 `D:\pgsql`，版本 17.11，角色 `26897`，本地 trust
- Maven 不在 PATH；本次使用 `_build/apache-maven-3.9.16/bin/mvn`（仓库外）
- 演示库：`xunwu_admin_test`；PR #4 预览库：`xunwu_pr4_test`

### 5.3 前端

```bash
cd frontend
npm install
npm run dev
# http://localhost:5173
```

- 默认 `/api` 代理到 8080
- Mock 模式：`frontend/.env.local` 设 `VITE_USE_MOCK=true`
- 真实后端：`VITE_USE_MOCK=false`

### 5.4 演示账号

| 身份 | 账号 | 密码 |
| --- | --- | --- |
| 管理员 | `admin` | `admin123456` |
| 学生（已认证） | `2023001` | `123456` |
| 学生 | `2023002` | `123456` |
| 学生 | `2023003` | `123456` |

登录页会显示“演示账号”卡片，点击自动填入。

## 6. 数据库

9 张表：

1. `users`：账号、角色、联系方式、`student_card_no`、`student_verified`
2. `categories`：物品分类
3. `locations`：楼栋/楼层，`parent_id` 自关联
4. `items`：失物/拾物，`zone`、`ai_keywords`、`ai_status`、`bump_count`、`last_bumped_at`、`expire_at`、`deleted_at`
5. `matches`：匹配结果，唯一键 `(lost_item_id, found_item_id)`
6. `claims`：认领，唯一键 `(item_id, claimant_id)`，`reason`
7. `handovers`：交接，`claim_id` 唯一
8. `notifications`：站内通知
9. `messages`：聊天

关键约束/索引：

- `items.status`：pending / matched / claimed / completed / cancelled
- `items.type`：lost / found
- `claims.status`：pending / approved / rejected
- 部分唯一索引：`uq_claims_approved_item ON claims(item_id) WHERE status='approved'`
  → 同一物品最多一条审核通过记录
- 认领、交接、匹配均有外键

注意：`demo_data.sql` 会把 4 个演示账号密码重置为表中的值；不要在真实数据上执行。

## 7. 后端要点

### 7.1 统一响应

```json
{ "code": 0, "message": "ok", "data": ... }
```

- 错误使用 HTTP 状态码，body 的 `code` 与 HTTP 一致
- 分页：`{ list, total, page, pageSize }`
- 认证：`Authorization: Bearer <JWT>`

### 7.2 控制器与接口

- `AuthController`：`POST /api/auth/register`、`POST /api/auth/login`、`GET /api/auth/me`
- `ItemController`：
  - `GET /api/items`（keyword/type/categoryId/locationId/zone/page/pageSize）
  - `POST /api/items`
  - `GET /api/items/{id}`（登录时含 `myClaim`）
  - `PUT /api/items/{id}`、`DELETE /api/items/{id}`（软删除）
  - `POST /api/items/{id}/bump`（擦亮，24h）
  - `GET /api/items/{id}/matches`
- `MatchController`：`POST /api/matches/{id}/confirm|reject`
- `ClaimController`：
  - `POST /api/claims`
  - `GET /api/claims/mine`
  - `POST /api/claims/{id}/approve`（可带 handTime/place）
  - `POST /api/claims/{id}/reject`（body `{reason}`）
- `HandoverController`：`POST /api/handovers`、`GET /api/handovers/{id}`
- `NotificationController`：`GET /api/notifications`、`POST /api/notifications/{id}/read`
- `MessageController`：会话、历史、发送、已读
- `BaseDataController`：公开 `GET /api/categories`、`/api/locations`
- `StatsController`：`GET /api/stats/locations` 高遗失地点
- `UploadController`：`POST /api/uploads/images`（登录，≤2MB）
- `AdminController`：用户/分类/地点/统计、分类地点增删改、用户角色/认证、手动清理
- 完整字段以 `docs/api.md` 为准

### 7.3 认领完整性（PR #4）

- `ClaimService.create` 用 `SELECT ... FOR UPDATE OF i` 锁物品
- 只允许 `pending / matched` 状态提交认领
- 审核通过同样锁物品，只允许 `pending / matched`
- 同一物品最多一条 `approved` 认领（部分唯一索引）
- 前端 `ItemDetail.vue` 的 `canClaim` 只允许 `pending / matched`
- 回归用例见 `docs/test-cases.md` 的 CI-01 ~ CI-09

### 7.4 AI 识图

- `AiImageService` 异步调用视觉模型
- 配置：`AI_ENABLED`、`AI_API_KEY`、`AI_BASE_URL`、`AI_MODEL`
- 上传图片是相对路径时，需 `APP_PUBLIC_BASE_URL` 供模型访问
- 返回关键词写入 `items.ai_keywords`（逗号分隔）和 `ai_status`
- `ai_status`：none / pending / done / fallback / failed
- 未配置 Key、调用失败或超时 → 标题/描述关键词回退，`fallback`
- 已验证：SiliconFlow `Qwen/Qwen3-VL-30B-A3B-Instruct` 能正确识别真实雨伞图
- 匹配文本会合并 `ai_keywords`

### 7.5 其他规则

- 匹配权重：分类 40、地点 25、时间 20、文本 15；Top 5
- 只允许失主/管理员确认、拒绝匹配
- 联系方式：匿名 null；登录非特权用户脱敏；发布者/管理员/已通过认领人完整
- 交接详情只允许认领人、发布者、管理员
- 擦亮：发布者/管理员，24h 一次，有效期延长 30 天
- 清理：每天 03:00 + 管理员手动触发；软删除过期/完成/取消超过 7 天
- 聊天：双方必须有一方是物品发布者；REST 轮询

## 8. 前端要点

- 页面：`Home`、`ItemList`、`ItemDetail`、`Publish`、`Login`、`Claims`、`Matches`、`HandoverDetail`、`Notifications`、`Chat`、`Admin`
- 视觉：`styles.css` 变量与全局 Element Plus 覆盖；首页品牌区 `BrandLogo.vue`
- 首页已去掉大 Hero 和五步条，直接从“最近发布”开始
- 列表：关键词搜索、寻物/招领、专区、分类胶囊、地点筛选、3 列卡片
- 卡片：图文一致、状态胶囊、AI 标记、助力/线索
- 详情：AI 关键词、状态、认领/联系/擦亮/匹配按钮、互助回声占位
- Mock：`src/mocks/index.js` 支持完整演示；图片已换成与标题一致的 Unsplash 图
- `normalizePage` 兼容 `{list,total}` / `{records,total}` / 数组
- 目前的测试：前端仅 `npm run build` + 手工验证，没有自动化测试

## 9. 已知坑与注意事项

1. **仓库是 public**：不要提交 `backend/application-local.yml`、`frontend/.env.local`、真实 Key。
2. AI Key 只在本地；换机器执行 `AI_API_KEY=... python backend/scripts/setup_local.py`。
3. 仓库自带 `demo_data.sql` 才能在新机器得到演示账号和 7 条物品；只跑 schema+seed 不会有。
4. `demo_data.sql` 会重置演示账号密码。
5. 当前机器 PostgreSQL 是 17.11，README/课程材料写 16；SQL 兼容。
6. Maven 未全局安装；可用 IDEA Maven 或安装 Maven 3.9+。
7. PPT 可能仍写“8 张表”“一期不做图片识别/聊天”，代码已经是 9 表 + AI + 聊天；答辩前要同步。
8. 学生卡专区目前依赖管理员在后台认证；认证后用户要重新登录/刷新才能在前端看到认证状态。
9. 上传图片后 AI 需要可访问的绝对 URL；相对 `/uploads/...` 要配 `APP_PUBLIC_BASE_URL`。
10. 聊天不是实时 WebSocket；前端 5 秒轮询。
11. 前端包体积约 1.1MB，Element Plus 全量引入，有构建警告但不影响运行。
12. `claim` 的 `(item_id, claimant_id)` 唯一约束意味着被驳回后不能新建第二条认领；目前通知不再承诺“可重新提交”。
13. “拾物小能手”称号功能已按需求删除，不要再恢复 `publisherBadge`。
14. 黑色双肩包已改为普通专区；目前学生卡专区没有演示物品，验证时用已认证学生（如 2023001）新发布一条。

## 10. 常用验证命令

```bash
# 后端
cd backend
mvn test

# 前端
cd frontend
npm ci
npm run build

# 健康检查
curl http://localhost:8080/api/health

# 认领状态回归
# pending / matched 可提交；claimed / completed / cancelled 返回 409
```

## 11. 建议下一步

1. 答辩前同步 PPT：9 张表、AI 识图、聊天、专区、擦亮、清理、后台 CRUD。
2. 加前端自动化测试（至少覆盖登录、发布、认领、审核、交接）。
3. 把聊天从轮询升级为 WebSocket/SSE（可选）。
4. 如果答辩要讲 AI：准备一张真实物品图 + 展示 `aiKeywords` / `aiStatus`；不要把 Key 放 PPT。
5. 如果要补齐向量检索：新增 pgvector 扩展、`image_embedding` 字段和余弦相似度排序，当前没有做。
6. 如果要部署：把上传目录换成对象存储，配置 `APP_PUBLIC_BASE_URL`、HTTPS、数据库密码、JWT Secret。

## 12. 交接检查清单

- [ ] `git status` 干净，`main` 与 `origin/main` 一致
- [ ] `backend/application-local.yml` 未提交
- [ ] `frontend/.env.local` 未提交
- [ ] `psql -f database/demo_data.sql` 后能登录 4 个演示账号
- [ ] 前端能打开首页、列表、详情、登录、后台、聊天
- [ ] AI 配 Key 后能识别一张公开图片；无 Key 时回退不报错
- [ ] `mvn test` 通过
- [ ] `npm run build` 通过
