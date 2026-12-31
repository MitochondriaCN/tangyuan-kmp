// 运行时配置文件：部署到 Serverless 静态托管（Cloudflare Workers / Pages / Vercel / Nginx）时，
// 可直接修改此文件而无需重新编译 WebAssembly 产物。
// 留空时自动检测：localhost 默认连接 http://localhost:5254，生产域名默认连接同源 <origin>/api。
globalThis.__TANGYUAN_CONFIG__ = {
    apiBaseUrl: "",
};
