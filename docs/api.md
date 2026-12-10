# 寻物雷达 API 契约

> 2026-11-24 已确认前后端契约。C / D 按本文档实现；改接口先改本文档，再改代码。

## 基础约定

- Base URL：`/api`
- 认证：`Authorization: Bearer <JWT>`
- 统一响应：`{ "code": 0, "message": "ok", "data": ... }`
- 成功 200，`code=0`；错误使用对应 HTTP 状态码，`code` 与 HTTP 状态一致，`data=null`
- 错误码：400 参数错误，401 未登录 / token 过期，403 无权限，404 不存在，409 冲突，500 服务器错误
- 登录密码错误返回 **400**，不要用 401；401 只用于未登录或 token 过期
- 字段命名：API 用 camelCase，数据库用 snake_case
- 时间格式：ISO-8601 带时区，如 `2026-11-24T15:00:00+08:00`

## 接口清单

| 模块 | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 认证 | POST | `/auth/register` | 注册 |
| 认证 | POST | `/auth/login` | 登录，返回 `{ token, user }` |
| 认证 | GET | `/auth/me` | 当前用户 |
| 信息发布 | GET | `/items` | 列表；筛选 `keyword`、`type`、`categoryId`、`locationId`、`zone`、`page`、`pageSize` |
| 信息发布 | POST | `/items` | 发布失物或拾物 |
| 信息发布 | GET | `/items/{id}` | 详情；登录时带 `myClaim` |
| 信息发布 | PUT | `/items/{id}` | 编辑，仅发布者 |
| 信息发布 | DELETE | `/items/{id}` | 软删除，仅发布者或管理员 |
| 匹配 | GET | `/items/{id}/matches` | 已发布物品的图像推荐，最多 5 条 |
| 匹配 | POST | `/matches/image-search` | 登录后上传图片手动查询，最多 6 条 |
| 匹配 | POST | `/matches/text-search` | 登录后按文字描述推荐招领帖 |
| 助手 | POST | `/assistant/chat` | 登录后查询文字、照片或平台用法 |
| 匹配 | POST | `/matches/{id}/confirm` | 确认匹配，仅失主 / 管理员 |
| 匹配 | POST | `/matches/{id}/reject` | 拒绝匹配，仅失主 / 管理员 |
| 认领 | POST | `/claims` | 提交认领与证据 |
| 认领 | GET | `/claims/mine` | 我发起的 + 我收到的认领 |
| 认领 | POST | `/claims/{id}/approve` | 通过，可带交接信息 |
| 认领 | POST | `/claims/{id}/reject` | 驳回，body `{ reason }` 必填 |
| 交接 | POST | `/handovers` | 补登记交接 |
| 交接 | GET | `/handovers/{id}` | 交接详情，仅双方 / 管理员 |
| 通知 | GET | `/notifications` | 通知列表 |
| 通知 | POST | `/notifications/{id}/read` | 标记已读 |
| 基础数据 | GET | `/categories` | 分类列表，公开 |
| 基础数据 | GET | `/locations` | 地点列表，公开 |
| 上传 | POST | `/uploads/images` | 图片上传，返回 `{ url }` |
| 后台 | GET | `/admin/users` | 用户管理 |
| 后台 | GET | `/admin/categories` | 分类管理 |
| 后台 | GET | `/admin/locations` | 地点管理 |
| 后台 | GET | `/admin/stats` | 统计 |
| 后台 | GET | `/admin/stats/locations` | 按地点汇总寻物、招领与帖子总数 |

## 已确认的契约

### 1. 列表、分页、筛选

- 所有列表统一返回 `{ list, total, page, pageSize }`。
- `GET /items` 筛选参数固定为 `type`、`categoryId`、`locationId`、`page`、`pageSize`。
- `GET /categories`、`GET /locations` 返回 `{ list: [...] }`。

### 2. 认领列表 `GET /claims/mine`

返回当前用户相关的两类记录：我发起的认领，以及我发布的物品收到的认领。

每条记录至少包含：

```json
{
  "id": 12,
  "itemId": 4,
  "itemTitle": "黑色雨伞",
  "itemType": "found",
  "claimantId": 3,
  "claimantName": "李四",
  "ownerId": 2,
  "ownerName": "张三",
  "evidence": "伞柄有蓝色挂绳",
  "status": "pending",
  "reason": null,
  "createdAt": "2026-11-24T15:00:00+08:00",
  "reviewedAt": null,
  "handoverId": null
}
```

只允许返回与当前用户相关的记录；支持 `role=all|claimant|owner`、`status`、`page`、`pageSize` 等可选参数，默认 `role=all`。

### 3. 审核通过与交接

`POST /claims/{id}/approve` 请求体可选：

```json
{
  "handTime": "2026-11-24T16:00:00+08:00",
  "place": "图书馆一楼服务台"
}
```

- **两个都传**：在一个事务里改 `claims.status=approved`、写 `handovers`、把 `items.status` 置为 `completed`、写通知；返回 `{ claim, handover }`。
- **两个都不传**：只改 `claims.status=approved` 并写通知，`items` 保持 `claimed`；返回 `{ claim, handover: null }`，之后用 `POST /handovers` 补登记。
- **只传一个**：400。
- 只有物品发布者或管理员可以操作；只允许 `pending` 状态，否则 409。

`POST /handovers` 用于补登记：只允许 `approved` 且没有 handover 的认领；事务里写 `handovers`、更新 `items.status=completed`、写通知；重复登记返回 409。

### 4. 联系方式可见性

`publisherContact` 的返回规则，列表和详情一致：

| 访问者 | 返回值 |
| --- | --- |
| 匿名 | `null` |
| 登录用户，非发布者，认领未通过 | 脱敏值，如 `138****2222` |
| 发布者本人、管理员、认领已通过的申请人 | 完整联系方式 |

必须由后端裁剪，不能依赖前端 `v-if` 隐藏。

### 5. 驳回理由

`POST /claims/{id}/reject` 请求体：

```json
{ "reason": "证据不足以证明物品归属" }
```

- `reason` 必填，1–200 字，缺少或超长返回 400。
- `claims` 表增加 `reason TEXT`，同时写入通知内容。
- 需要同步修改 `database/schema.sql`，并新增迁移脚本。
- 返回的 claim 对象包含 `reason`。

### 6. 交接详情 `GET /handovers/{id}`

必须登录，只允许认领人、物品发布者、管理员访问，其他用户 403。

返回字段：

```json
{
  "id": 1,
  "claimId": 1,
  "itemId": 6,
  "itemTitle": "钥匙串",
  "itemType": "found",
  "ownerId": 2,
  "ownerName": "张三",
  "ownerContact": "13811112222",
  "claimantId": 4,
  "claimantName": "王五",
  "claimantContact": "13855556666",
  "handTime": "2026-11-20T16:00:00+08:00",
  "place": "图书馆一楼服务台",
  "createdAt": "2026-11-20T15:30:00+08:00"
}
```

### 7. 物品详情的 `myClaim`

`GET /items/{id}` 对登录用户返回当前用户对该物品的认领状态：

```json
"myClaim": {
  "id": 12,
  "status": "pending",
  "createdAt": "2026-11-24T15:00:00+08:00"
}
```

没有认领或匿名访问时为 `null`。前端据此显示「已申请」，不能只靠页面内临时状态。

### 8. 匹配操作权限

`POST /matches/{id}/confirm`、`POST /matches/{id}/reject` 只允许**失主**（lost item 的发布者）或管理员操作；拾物发布者只能查看，不能确认或拒绝。后端必须强制。

### 9. 图片上传

`POST /uploads/images`：登录后可用，`multipart/form-data`，字段名 `file`。

- 只接受图片类型，大小不超过 2MB。
- 返回 `{ "url": "https://..." }`。
- 发布页拿到 `url` 后，随 `POST /items` 的 `imageUrl` 字段提交。

## 实现分工

### C 需要实现

- `claims.reason` 字段及迁移脚本。
- `GET /claims/mine` 返回两类记录和完整字段。
- `approve` 支持可选交接信息，并保证一个事务。
- `reject` 接收并保存 `reason`。
- 联系方式裁剪和 `myClaim` 字段。
- `GET /handovers/{id}` 权限和双方字段。
- 公开分类/地点接口、图片上传接口。
- 匹配确认/拒绝权限。

### D 需要跟进

- ItemList 筛选参数改为 `categoryId`、`locationId`。
- Claims 审批时把 `handTime`、`place` 一起传给 approve，不再单独调 handovers（补登记场景除外）。
- ItemDetail 用 `myClaim` 初始化「已申请」按钮。
- `http.js` 错误分支补 `error.code = error.response?.data?.code ?? error.response?.status`。
- Mock 同步新的响应字段、权限和联系方式规则。

## 约定

- 改接口先改本文档，再改代码。
- 每个接口至少自测：正常、参数错误、未登录、无权限。
- 表结构或接口字段变化，同步更新本文档和答辩 PPT 第 6、7 页。

## 实现说明

> 2026-11-24 C 端实现补充，不改动上文已确认的契约条款。

### 数据库新列与迁移

- `items.image_url VARCHAR(512)`：发布/编辑时随 `imageUrl` 提交，列表与详情原样返回。
- `claims.reason TEXT`：驳回理由，`approve` 时为 `null`。
- 两列已同步进 `database/schema.sql`；存量库执行迁移脚本 `database/migrations/20261124_add_item_image_and_claim_reason.sql`（`ADD COLUMN IF NOT EXISTS`，可重复执行）。

### 图像匹配

后端调用 SiliconFlow 的 `/chat/completions`，由 `Qwen/Qwen3-VL-30B-A3B-Instruct` 直接比较查询照片和候选照片，返回 0 到 1 的视觉匹配分。仅将用于比对的图片和任务指令发送给模型。

- 两种查询都只保留相反类型、状态为 `pending` 或 `matched`、未过期、未软删除且有可读取照片的物品。按相似度降序排列，同分按物品 ID 升序。
- 自动推荐使用来源物品的图片和分类，排除来源发布者的物品。只有 `similarity > 0.15` 才会返回，最多 5 条。后台在发布或修改图片、分类后处理，入选且 `similarity >= 0.60` 的待确认配对向双方各发送一条站内通知，每对只发送一次。拒绝过的配对会从推荐排除。
- 手动查询 `POST /matches/image-search` 使用 `multipart/form-data`。字段为 `file`（图片，≤2 MB）、`type`（用户手中线索的类型，`lost` 或 `found`）、可选 `categoryId`。排除当前用户发布的物品，不写入配对或通知。只返回 `similarity > 0.15` 的结果，最多 6 条。
- 两种响应均包含候选详情字段、视觉模型分数 `similarity` 和百分制 `score`。阈值和排序使用未四舍五入的相似度。手动查询没有配对 ID 或确认状态。照片无效时手动接口返回 400，模型不可用时返回 503。

### 文字推荐与找物助手

- `POST /matches/text-search` 接收 JSON `{ description }`，描述限 300 字。返回 `mode`（`ai` 或 `keyword`）和 `posts`，每项对应已有招领帖并含 `evidence` 线索。
- `POST /assistant/chat` 接收 `multipart/form-data`。文字通过 `message` 传递，可用 `previousMessage` 补充上一条消息。查询照片使用 `file`，同时可传 `type`（`lost` 或 `found`，默认 `lost`）和 `categoryId`。文字或照片至少提供一项。
- 助手返回 `{ message, posts, actions }`。帖子可包含 `evidence` 或视觉 `score`，功能入口为 `{ label, path }`。

### 物品与匹配响应字段

- 物品列表 / 详情统一用 `userId` 表示发布者 id（前端 `isOwner`、`canOperate` 依赖该字段），同时返回 `publisherName`、`publisherContact`；匿名时 `publisherContact=null`，登录但无完整权限时为脱敏值。
- `GET /items/{id}/matches` 每条结果至少包含：
  - `id`：match id，确认 / 拒绝用它；
  - `lostItemId`、`foundItemId`：匹配双方；
  - `otherId`、`otherTitle`、`otherDescription`、`otherType`：候选物品；
  - `score`、`reasons`、`status`。
- 无效或过期 token 访问公开接口时按匿名处理，不返回 401；受保护接口由 `UserContext.require()` 返回 401。

### 图片本地存储与 URL 规则

- 存储目录：`app.upload.dir`（默认 `uploads`，相对 backend 工作目录），可用环境变量 `UPLOAD_DIR` 覆盖。
- 文件名：`UUID.扩展名`（白名单 jpg/jpeg/png/gif/webp），不使用原始文件名。
- 访问路径：`/uploads/{filename}`，由后端静态资源映射直接对外提供。
- 返回 URL：`{UPLOAD_PUBLIC_BASE_URL}/uploads/{filename}`；`UPLOAD_PUBLIC_BASE_URL` 为空时返回相对路径 `/uploads/{filename}`。


## 2026-12-01 扩展功能

### 学生卡专区

- `users` 增加 `student_card_no`、`student_verified`；注册可传 `studentCardNo`，默认未认证。
- `items` 增加 `zone`，取值 `general` / `student_card`。
- 发布或编辑到 `student_card` 专区要求用户已认证（管理员例外），否则 403。
- `GET /items` 增加 `zone` 筛选参数。
- 管理员用 `PATCH /admin/users/{id}` 修改 `role` 和 `studentVerified`。

### 图像匹配状态

- 详情和列表沿用 `aiStatus`，取值为 `none/pending/done/failed`。自动配对分数按模型和两张照片地址缓存，照片换新后重新评分。手动查询不保存查询照片或评分。
- 后台分批处理存量照片和更新的物品。站内照片从本地上传目录读取，外链仅从 `IMAGE_MATCH_EXTERNAL_HOSTS` 中配置的 HTTPS 主机读取。
- 服务默认配置为 `https://api.siliconflow.cn/v1`、`Qwen/Qwen3-VL-30B-A3B-Instruct`，通过后端环境变量 `AI_API_KEY` 提供密钥。

### 擦亮与定时清理

- `items` 增加 `bump_count`、`last_bumped_at`、`expire_at`（默认创建后 30 天）。
- `POST /items/{id}/bump`：发布者/管理员，24 小时内只能一次；热度 +1，有效期延长 30 天。
- 列表按 `COALESCE(last_bumped_at, created_at)` 倒序。
- `ItemCleanupJob` 每天 03:00 软删除过期、已完成/已取消超过 7 天的物品；管理员也可 `POST /admin/cleanup` 手动触发。

### 聊天

- 新增 `messages` 表：`item_id, sender_id, receiver_id, content, is_read, created_at`。
- `GET /messages/conversations`：会话列表（物品、对方、最后一条、未读数）。
- `GET /messages?itemId=&otherUserId=`：聊天记录，并标记对方消息已读。
- `POST /messages`：发送 `{ itemId, receiverId, content }`。
- `POST /messages/read?itemId=&otherUserId=`：标记已读。
- 聊天双方必须有一方是物品发布者。

### 高遗失地点

- `GET /stats/locations`：公开接口，按失物数量返回 Top 10 地点。

### 管理员初始化

- 首次启动且库里没有管理员时，后端读取 `app.admin.init-student-no` / `app.admin.init-password` 创建管理员。
- 配置方式：`ADMIN_INIT_STUDENT_NO`、`ADMIN_INIT_PASSWORD`，或复制 `backend/application-local.example.yml` 为 `application-local.yml`。
- 已存在管理员时不会重复创建；已有同号学生账号会被提升为管理员（密码不变）。

### 后台管理

- 分类：`POST/PUT/DELETE /admin/categories`、`/admin/categories/{id}`。
- 地点：`POST/PUT/DELETE /admin/locations`、`/admin/locations/{id}`。
- 用户：`PATCH /admin/users/{id}`，可改角色和学生卡认证。
- `GET /admin/stats` 返回总览。`GET /admin/stats/locations` 仅对管理员开放，按总数降序返回 `{ locationId, building, floor, totalCount, lostCount, foundCount }` 数组，同数按地点编号升序。统计有地点且未删除的帖子，包含已完成记录。公开失物排行继续使用 `GET /stats/locations`。

### 数据库迁移

存量库执行 `database/migrations/20261201_full_features.sql`；新库直接跑 `database/schema.sql`。

启用图像匹配前，存量库执行 `database/migrations/20261206_qwen_image_matching.sql`，它兼容此前使用本地图像匹配的库。
