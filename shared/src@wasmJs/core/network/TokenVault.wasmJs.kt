package ink.qingshuige.tangyuan.core.network

import androidx.compose.runtime.Composable
import eu.anifantakis.lib.ksafe.KSafe
import eu.anifantakis.lib.ksafe.KSafeConfig
import eu.anifantakis.lib.ksafe.awaitCacheReady
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => Boolean(globalThis.crypto && globalThis.crypto.subtle)")
private external fun jsHasWebCrypto(): Boolean

private const val FALLBACK_TOKEN_KEY = "tangyuan_auth_token_fallback"

private object WebTokenVaultHolder {
    val ksafe: KSafe? by lazy {
        if (!jsHasWebCrypto()) return@lazy null
        runCatching {
            KSafe(
                fileName = AUTH_VAULT_FILE_NAME,
                config = KSafeConfig(appNamespace = APP_NAMESPACE),
            )
        }.getOrNull()
    }
}

internal actual val ksafeNeedsAsyncInit: Boolean = true

@Composable
internal actual fun BindPlatformTokenStorageContext() = Unit

internal actual fun getOrCreateAuthKSafe(): KSafe? = WebTokenVaultHolder.ksafe

internal actual suspend fun awaitKSafeReady(ksafe: KSafe) {
    ksafe.awaitCacheReady()
}

internal actual fun readFallbackToken(): String? =
    jsLocalStorageGet(FALLBACK_TOKEN_KEY)?.takeIf { it.isNotBlank() }

internal actual fun writeFallbackToken(token: String?) {
    if (token.isNullOrBlank()) {
        jsLocalStorageRemove(FALLBACK_TOKEN_KEY)
    } else {
        jsLocalStorageSet(FALLBACK_TOKEN_KEY, token)
    }
}
