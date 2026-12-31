// 运行时配置文件：部署到 Cloudflare Workers / Pages / OpenResty 时可直接修改而无需重新编译 Wasm。
// 留空时自动检测：localhost 默认连接 http://localhost:5254，生产环境默认连接 https://ty.qingshuige.ink/api。
globalThis.__TANGYUAN_CONFIG__ = {
    apiBaseUrl: "",
};
