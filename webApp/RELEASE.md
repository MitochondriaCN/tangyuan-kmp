# Web（Kotlin/Wasm）Serverless 构建与发布

在仓库根目录执行：

## 一键构建 Release 产物

```bash
# 可选：构建时直接注入生产后端 API 地址（也可部署后再改 config.js）
TANGYUAN_API_BASE_URL="https://api.your-domain.example.com" ./scripts/build-web-release.sh
```

或分步执行：

```bash
./kotlin build -p wasmJs -m webApp -v release
node scripts/patch-skiko-safari.mjs
```

产物位于 `build/tasks/_webApp_buildWasmJsAppWasmJsRelease/`。

## Serverless 部署方式

### 1. Cloudflare Workers Static Assets（推荐）

仓库根目录已提供 `wrangler.jsonc`（已启用 `not_found_handling: "single-page-application"`）：

```bash
npx wrangler deploy
```

### 2. Cloudflare Pages / Netlify

产物目录内已自动打包 `_headers` 与 `_redirects`：
- `.wasm` 明确返回 `Content-Type: application/wasm` 与长期不可变缓存
- `index.html` 与 `config.js` 返回 `Cache-Control: no-cache`，便于热更新后端地址
- 任意子路径回退到 `/index.html`

### 3. Vercel

仓库根目录已提供 `vercel.json`，直接连接仓库或执行 `npx vercel --prod` 即可。

## 后端与对象存储兼容性清单

1. **同源路径架构（`/` 前端 + `/api` 后端）**：生产环境默认连接 `https://ty.qingshuige.ink/api`（与前端同源时无 API CORS 问题；仍可通过 `config.js` 或「我的 → 后端服务连接」热切换）。在 OpenResty 中用 `location ^~ /api/` 配合带末尾斜杠的 `proxy_pass http://127.0.0.1:5254/;` 剥离 `/api` 前缀即可，`TangyuanBackend` 无需修改路由。
2. **Cloudflare R2 / S3 CORS**：若后端启用 `ImageStorage__Provider=R2`（`GET /api/image/{guid}` 会 `302` 重定向至 R2 预签名/CDN 地址），需为 R2 存储桶配置允许 `https://ty.qingshuige.ink` 的 `GET` / `HEAD` CORS 规则，否则浏览器 Wasm（Coil3 `fetch`）无法读取跨域重定向后的图片字节流。
3. **浏览器要求**：依赖 WebAssembly GC（Chrome 119+、Edge 119+、Firefox 120+、Safari 18.2+）；`index.html` 已内置 WasmGC 探测与 WebGL `WEBGL_debug_renderer_info` 兼容补丁，老旧浏览器会直接展示友好升级提示。
4. **Safari 兼容性**：`scripts/patch-skiko-safari.mjs` 修复了 WebKit Bug 329421 / CMP-10986 在尾调用 Wasm 导出函数时损坏浮点参数导致的白屏问题。
