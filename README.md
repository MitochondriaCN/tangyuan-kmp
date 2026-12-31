# tangyuan-kmp

糖原社区（[TangyuanBackend](https://github.com/MitochondriaCN/TangyuanBackend)）的 Kotlin Multiplatform + Compose Multiplatform 跨平台前端。

以 **Web（Kotlin/Wasm）Serverless 静态部署**为第一优先目标，同时保留 Desktop（JVM）、Android 与 iOS 跨平台模块骨架，使用 [Kotlin Toolchain（Amper）](https://kotlin-toolchain.org/dev/) 构建。

## 核心特性

- **完整对接 TangyuanBackend 12 大接口模块**：
  - **糖原广场**：顶部最新公告栏、PhiloTaxis 循秩推荐（支持领域均衡采样与去重续加载）、按周漫游、随便看看。
  - **社区领域**：宽屏主从双栏 / 移动端二级联动，展示领域活跃统计（总帖数、24h、7 天），管理员支持领域的增删改。
  - **发帖与详情**：支持多图上传（最多 3 张，自动处理后端 `409 existingImage` SHA-256 秒传去重）、版主/管理员发公告、帖子详情大图灯箱、二级嵌套评论与回复附图、内容删除与版主管理。
  - **探索搜索**：统一搜索框支持帖子、用户、评论三维度分页检索。
  - **社交与通知**：用户公开主页、关注/取关、关注与粉丝列表、未读消息角标、单条与一键全部已读并直达源内容。
  - **个人中心与管理**：游客免登录浏览 + 写操作引导登录、头像上传与资料编辑、修改密码、账号注销、管理员 `ImageUpload` 动态配置编辑、运行时切换后端 API 地址与 `/health/check` 连通性测速。
- **Serverless Wasm 深度兼容**：
  - 内置 `scripts/patch-skiko-safari.mjs` 修复 Safari/WebKit 尾调用 Wasm 白屏问题（CMP-10986）。
  - `index.html` 内置 `WEBGL_debug_renderer_info` 兜底补丁与 WasmGC 运行时能力探测。
  - 支持通过部署目录的 `config.js` 零重构注入后端地址，亦可于前端「我的 → 后端服务连接」动态切换。
  - Coil3 使用独立无鉴权 `HttpClient`，避免向 Cloudflare R2 / S3 预签名重定向链接泄露 `Authorization` 头。
  - Token 存储支持 KSafe → `localStorage` → 内存三级降级（兼容 HTTP 局域网调试与 Safari 隐私模式）。
  - 开箱即用的 Cloudflare Workers（`wrangler.jsonc`）、Cloudflare Pages / Netlify（`_headers` + `_redirects`）与 Vercel（`vercel.json`）配置。

## 目录结构

```text
tangyuan-kmp/
├── project.yaml / libs.versions.toml   # Kotlin Toolchain (Amper) 项目与依赖目录
├── shared/                             # 跨平台共享模块（core / data / di / presentation）
├── webApp/                             # Web (Kotlin/Wasm) 入口与 Serverless 静态资源
├── desktopApp/                         # Desktop (JVM) 入口
├── androidApp/                         # Android 入口
├── iosApp/                             # iOS 入口
├── scripts/                            # Wasm Release 构建与 Safari 补丁脚本
├── wrangler.jsonc                      # Cloudflare Workers Static Assets 配置
└── vercel.json                         # Vercel 静态部署配置
```

## 快速开始

### 本地联调（配合 TangyuanBackend）

1. 启动后端（默认监听 `http://localhost:5254`，确保 `Cors:AllowedOrigins` 允许本地前端端口，如 `http://localhost:8080` 或 `*`）。
2. 启动 Web（Kotlin/Wasm）开发服务：

```bash
./kotlin run -m webApp
```

或运行 Desktop（JVM）：

```bash
./kotlin run -m desktopApp
```

### 构建生产 Wasm 包

```bash
TANGYUAN_API_BASE_URL="https://api.your-domain.example.com" ./scripts/build-web-release.sh
```

详细 Serverless 部署与 R2 CORS 配置说明请见 [webApp/RELEASE.md](./webApp/RELEASE.md)。
