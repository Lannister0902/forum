# 校园互动交流平台（BBS）

前后端分离的校园论坛系统，后端 Spring Boot 3，前端 Vue 3。

## 功能特性

- **账户体系**：邮箱验证码注册、登录、找回密码；BCrypt 加密存储
- **认证授权**：JWT 无状态认证，Spring Security 基于角色的权限控制（user / admin）；登出通过 Redis 黑名单使令牌失效
- **论坛**：帖子发布与编辑（Quill 富文本，内容以 Delta JSON 存储）、分类浏览、置顶、匿名帖
- **互动**：评论与引用回复、点赞、收藏、站内通知
- **个人中心**：资料编辑、头像上传、字段级隐私设置
- **管理后台**：用户管理、帖子管理
- **图片存储**：MinIO 对象存储，后端代理转发，不暴露存储地址
- **AI 助手**：Spring AI + SSE 流式输出，经本地 MaxKB 网关调用 DeepSeek

## 技术栈

| 后端 | 前端 |
|---|---|
| Spring Boot 3.5 / Java 17 | Vue 3 + Vite |
| Spring Security 6 + JWT(auth0) | Vue Router 4 + Pinia |
| MyBatis-Plus | Element Plus |
| MySQL 8 | Axios |
| Redis（缓存 / 限流 / 验证码 / 令牌黑名单） | Quill 富文本编辑器 |
| RabbitMQ（异步发送邮件） | |
| MinIO（对象存储） | |
| Spring AI（DeepSeek） | |
| springdoc-openapi（Swagger） | |

## 目录结构

```
my-project-backend/   Spring Boot 后端
my-project-frontend/  Vue 3 前端
start-dev.bat         一键启动（中间件 + 前后端）
start-middleware.bat  启动中间件（MySQL / Redis / RabbitMQ / MinIO / MaxKB）
reserve-ports.bat     中间件端口预留（可选，需管理员）
```

## 环境依赖

- JDK 17、Node.js 18+
- MySQL 8（数据库名 `study`）
- Redis、RabbitMQ、MinIO（开发环境推荐 WSL + Docker）
- 可选：MaxKB（本地 AI 网关，监听 8099），未启动时仅 AI 聊天不可用

## 快速启动

**Windows 一键启动中间件**：双击 `start-middleware.bat`，启动 MySQL 服务、Docker 容器（Redis / RabbitMQ / MinIO / MaxKB）及 WSL 保活窗口，并打印各端口状态。

**在 IntelliJ IDEA 中开发**：先运行 `start-middleware.bat`，然后在 IDEA 中运行 `MyProjectBackendApplication`（需勾选 Maven 的 *Delegate IDE build/run actions to Maven*，或在运行配置的 VM options 中加 `-Dspring.profiles.active=dev`，否则配置中的 `@environment@` 占位符不会被替换），前端在 IDEA 终端执行 `npm run dev`。

手动启动：

```bash
# 1. 中间件
docker start redis rabbitmq minio maxkb

# 2. 后端（默认 dev 环境，端口 8080）
cd my-project-backend
mvn spring-boot:run

# 3. 前端（端口 5173）
cd my-project-frontend
npm install
npm run dev
```

访问地址：

| 服务 | 地址 |
|---|---|
| 前端 | http://localhost:5173 |
| 接口文档 | http://localhost:8080/swagger-ui/index.html |
| RabbitMQ 管理台 | http://localhost:15672 |
| MinIO 控制台 | http://localhost:9090 |
| AI 网关（MaxKB） | http://localhost:8099 |

## 配置说明

开发环境配置位于 `my-project-backend/src/main/resources/application-dev.yml`（数据库、Redis、RabbitMQ、MinIO、邮件、JWT、限流与 AI 网关等），生产环境可通过 Maven `-P prod` 切换。Maven 默认激活 `dev` profile。

## 注意事项

- 仓库未包含数据库初始化脚本，`study` 库的表结构需自行建表（按 `entity/dto` 下的实体类字段创建）
- 邮箱验证码依赖 SMTP 配置；AI 聊天依赖 8099 端口的本地网关
- 生产环境建议：密钥外置为环境变量、关闭或鉴权 Swagger、收紧 CORS
- 该项目模拟运行时Redis、RabbitMQ、MinIO、MaxKB等中间件部署在wsl-Docker，MySQL部署在宿主机
