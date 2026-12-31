package ink.qingshuige.tangyuan.core.network

import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """() => {
        try {
            const cfg = globalThis.__TANGYUAN_CONFIG__;
            if (cfg && typeof cfg.apiBaseUrl === 'string' && cfg.apiBaseUrl.trim().length > 0) {
                return cfg.apiBaseUrl.trim();
            }
        } catch (_) {}
        return null;
    }"""
)
private external fun jsConfiguredApiBaseUrl(): String?

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """() => {
        try {
            const loc = globalThis.location;
            if (!loc) return 'http://localhost:5254';
            const host = (loc.hostname || '').toLowerCase();
            if (host === 'localhost' || host === '127.0.0.1' || host === '::1') {
                return 'http://localhost:5254';
            }
            if (loc.origin && loc.origin !== 'null') {
                return loc.origin + '/api';
            }
        } catch (_) {}
        return 'http://localhost:5254';
    }"""
)
private external fun jsAutoDetectedApiBaseUrl(): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(key) => {
        try {
            return globalThis.localStorage ? globalThis.localStorage.getItem(key) : null;
        } catch (_) {
            return null;
        }
    }"""
)
internal external fun jsLocalStorageGet(key: String): String?

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(key, value) => {
        try {
            if (globalThis.localStorage) {
                globalThis.localStorage.setItem(key, value);
            }
        } catch (_) {}
    }"""
)
internal external fun jsLocalStorageSet(key: String, value: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(key) => {
        try {
            if (globalThis.localStorage) {
                globalThis.localStorage.removeItem(key);
            }
        } catch (_) {}
    }"""
)
internal external fun jsLocalStorageRemove(key: String)

private const val STORAGE_KEY_API_BASE_URL = "tangyuan_api_base_url"

internal actual fun resolveDefaultApiBaseUrl(): String =
    jsConfiguredApiBaseUrl() ?: jsAutoDetectedApiBaseUrl()

internal actual fun readSavedApiBaseUrlOverride(): String? =
    jsLocalStorageGet(STORAGE_KEY_API_BASE_URL)

internal actual fun saveApiBaseUrlOverride(url: String?) {
    if (url.isNullOrBlank()) {
        jsLocalStorageRemove(STORAGE_KEY_API_BASE_URL)
    } else {
        jsLocalStorageSet(STORAGE_KEY_API_BASE_URL, url)
    }
}
