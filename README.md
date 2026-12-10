# 寻物雷达 · 校园失物智能匹配与认领平台

数据库课程设计项目代码库。前后端分离，数据库设计是重点。

## 技术栈

- 前端：Vue 3、Vite、Element Plus、Pinia、Axios
- 后端：Java 21、Spring Boot 3、MyBatis、JWT
- 数据库：PostgreSQL 16
- 视觉匹配：SiliconFlow、Qwen/Qwen3-VL-30B-A3B-Instruct
- 构建：Maven、npm

## 目录

- `backend/`：Spring Boot 后端
- `frontend/`：Vue 3 前端
- `database/`：建表、种子数据、迁移
- `docs/`：接口契约
- `demo/windows/`：Windows 便携启动脚本、演示照片和演示库

## 核心设计

- 角色：游客、学生、管理员
- 流程：发布 → 匹配 → 通知 → 认领审核 → 交接归档
- 8 张业务表：users、categories、locations、items、matches、claims、handovers、notifications；另有 messages 聊天表和 image_match_scores 评分缓存表
- 图像匹配：由 Qwen3-VL 直接比较照片并按模型分数排序。手动以图查找最多 6 条，自动推荐最多 5 条，均要求相似度大于 0.15。自动推荐达到 0.60 时通知双方。
- 找物助手：在一个对话入口描述失物、上传照片或查询平台使用方法。文字推荐使用现有招领帖，模型不可用时按关键词检索。
- 认领通过：claims 状态 + handovers + notifications 在同一个事务里

## 快速开始

### 1. 数据库

```bash
createdb xunwu_leida
psql -d xunwu_leida -f database/schema.sql
psql -d xunwu_leida -f database/seed.sql
# 演示账号 + 7 条图文一致的演示物品
psql -d xunwu_leida -f database/demo_data.sql
```

已有数据库在本次升级前执行：

```bash
psql -v ON_ERROR_STOP=1 -d xunwu_leida -f database/migrations/20261206_qwen_image_matching.sql
```

### 2. 后端

需要 JDK 21、Maven 3.9+（或 IDEA 自带的 Maven）。通过环境变量 `AI_API_KEY` 提供 SiliconFlow 密钥。服务地址和模型默认已配置，可分别通过 `AI_BASE_URL` 和 `AI_MODEL` 覆盖。

```bash
cd backend
# 先通过终端环境或 IDE 的运行配置设置 AI_API_KEY
# 本地数据库可配置 DB_URL、DB_USER、DB_PASSWORD、JWT_SECRET
mvn spring-boot:run
```

`demo_data.sql` 会写入以下演示账号：

| 身份 | 账号 | 密码 |
| --- | --- | --- |
| 管理员 | `admin` | `admin123456` |
| 学生（已认证） | `2023001` | `123456` |
| 学生 | `2023002` | `123456` |
| 学生 | `2023003` | `123456` |

首次启动且库里没有管理员时，会按 `app.admin.init-*` 创建管理员；已有 `demo_data.sql` 的 admin 时不会重复创建。

健康检查：`GET http://localhost:8080/api/health`

### 3. 前端

```bash
cd frontend
npm install
npm run dev
```

默认地址 `http://localhost:5173`，`/api` 和 `/uploads` 代理到 8080。登录后从首页或导航栏进入「找物助手」。发布带图物品后，可在详情打开「图像匹配推荐」。

后台会分批处理存量图片和待匹配的物品。需要评分时，后端将压缩后的照片发送给 SiliconFlow。自动匹配会缓存配对分数，以便复用。本地上传的图片从上传目录读取；外链仅从 `IMAGE_MATCH_EXTERNAL_HOSTS` 配置的 HTTPS 主机读取，默认包含演示数据使用的 `images.unsplash.com`。

## 分支与提交

- `main` 保持可运行，不直接开发。
- 功能分支：`feat/match`、`fix/claim-transaction`。
- 提交信息：`feat: 发布失物接口`、`fix: 重复认领校验`。
- 合并前至少自测主流程。

完整流程、分工提交内容和 PR 检查见 `CONTRIBUTING.md`。

## 文档

- 接口契约：`docs/api.md`
- 建表脚本：`database/schema.sql`
- 便携启动与 14 条带图演示数据：[Windows 演示包说明](demo/windows/README.md)

## 说明

课件、讲稿、任务指导不在本仓库，避免大文件。
