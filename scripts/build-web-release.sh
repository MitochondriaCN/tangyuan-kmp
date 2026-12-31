#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

./kotlin build -p wasmJs -m webApp -v release
node scripts/patch-skiko-safari.mjs

OUT_DIR="build/tasks/_webApp_buildWasmJsAppWasmJsRelease"
if [[ -n "${TANGYUAN_API_BASE_URL:-}" ]]; then
    cat > "${OUT_DIR}/config.js" <<EOF
globalThis.__TANGYUAN_CONFIG__ = {
    apiBaseUrl: "${TANGYUAN_API_BASE_URL}",
};
EOF
    echo "Injected TANGYUAN_API_BASE_URL=${TANGYUAN_API_BASE_URL} into ${OUT_DIR}/config.js"
fi

echo "Release Wasm bundle ready at: ${OUT_DIR}"
ls -lh "${OUT_DIR}"
