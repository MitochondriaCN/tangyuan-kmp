package ink.qingshuige.tangyuan.core.network

private const val KEY_API_BASE_URL = "api_base_url_override"

internal actual fun resolveDefaultApiBaseUrl(): String = "https://ty.qingshuige.ink/api"

internal actual fun readSavedApiBaseUrlOverride(): String? =
    runCatching {
        getOrCreateAuthKSafe()?.getDirect(KEY_API_BASE_URL, "")?.takeIf { it.isNotBlank() }
    }.getOrNull()

internal actual fun saveApiBaseUrlOverride(url: String?) {
    val store = getOrCreateAuthKSafe() ?: return
    runCatching {
        if (url.isNullOrBlank()) {
            store.deleteDirect(KEY_API_BASE_URL)
        } else {
            store.putDirect(KEY_API_BASE_URL, url)
        }
    }
}
