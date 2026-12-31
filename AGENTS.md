# AGENTS.md

## 项目概览

`tangyuan-kmp` 是糖原社区（[TangyuanBackend](https://github.com/MitochondriaCN/TangyuanBackend)）的 Kotlin Multiplatform + Compose Multiplatform 跨平台前端，以 Web（Kotlin/Wasm）Serverless 静态部署为核心目标，同时保留 Desktop（JVM）、Android 与 iOS 跨平台骨架。

## 构建工具与验证

- 构建工具：Kotlin Toolchain（Amper），根目录 `./kotlin`（Linux/macOS）与 `kotlin.bat`（Windows）自动拉取固定版本工具链。
- 本项目不强制编写单元测试；修改后通过以下命令验证编译：
  - 验证 Web Wasm Release：`./scripts/build-web-release.sh`
  - 验证共享模块（Wasm + JVM）：`./kotlin build -p wasmJs -m webApp && ./kotlin build -p jvm -m desktopApp`

## Serverless Wasm 兼容性约束

1. **Safari / WebKit 尾调用补丁**：每次发布 Web 产物前必须执行 `node scripts/patch-skiko-safari.mjs`，规避 WebKit Bug 329421 / CMP-10986。
2. **运行时 API 地址注入**：禁止把生产后端地址硬编码进 Kotlin 代码后发版；Web 端通过 `webApp/resources/config.js` 的 `globalThis.__TANGYUAN_CONFIG__.apiBaseUrl` 注入，并允许用户在「我的 → 后端服务连接」中临时覆写（存 `localStorage`）。
3. **无鉴权图片拉取**：Coil3 使用独立的纯净 `HttpClient`，严禁向 `/image/{guid}` 重定向后的 Cloudflare R2 / S3 预签名链接携带业务 `Authorization: Bearer` 头。
4. **WebCrypto 降级容错**：在非 HTTPS 或隐私模式下 `crypto.subtle` 不可用时，Token 存储自动从 KSafe 降级到 `localStorage`，再降级到内存会话。
5. **游客友好模式**：所有公开读接口（广场推荐、公告、领域、帖子详情、评论、用户公开主页、搜索）均无需登录；仅写操作、通知与个人中心引导登录。

## UI 规范

- `TopAppBar` 的 `actions` 仅放图标按钮；带文本的筛选 Chip 行放在标题下方，多行吸顶头部由单个 `Surface` 包裹并根据 `listState.canScrollBackward` 切换背景色。
- 宽屏（Web / Desktop）下内容流采用居中有界宽度（`widthIn(max = 860.dp)`）或主从双栏布局。
