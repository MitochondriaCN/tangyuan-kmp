package ink.qingshuige.tangyuan.core.network

import eu.anifantakis.lib.ksafe.KSafe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface TokenProvider {
    val tokenFlow: StateFlow<String?>
    val isReady: StateFlow<Boolean>
    val unauthorizedEvents: SharedFlow<Unit>

    suspend fun awaitReady()
    fun getToken(): String?
    fun updateToken(token: String?)
    fun clearToken()
    fun onUnauthorized()
}

class PersistentTokenProvider(
    private val ksafeProvider: () -> KSafe?,
) : TokenProvider {
    private val _tokenFlow = MutableStateFlow<String?>(null)
    override val tokenFlow: StateFlow<String?> = _tokenFlow.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    override val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _unauthorizedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val unauthorizedEvents: SharedFlow<Unit> = _unauthorizedEvents.asSharedFlow()

    private val initMutex = Mutex()
    private var resolvedKSafe: KSafe? = null

    init {
        if (!ksafeNeedsAsyncInit) {
            resolvedKSafe = ksafeProvider()
            _tokenFlow.value = resolvedKSafe?.readStoredToken() ?: readFallbackToken()
            _isReady.value = true
        }
    }

    override suspend fun awaitReady() {
        if (_isReady.value) return
        initMutex.withLock {
            if (_isReady.value) return
            val store = ksafeProvider().also { resolvedKSafe = it }
            if (store != null) {
                try {
                    awaitKSafeReady(store)
                    if (_tokenFlow.value == null) {
                        _tokenFlow.value = store.readStoredToken() ?: readFallbackToken()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    currentCoroutineContext().ensureActive()
                    if (_tokenFlow.value == null) {
                        _tokenFlow.value = readFallbackToken()
                    }
                }
            } else if (_tokenFlow.value == null) {
                _tokenFlow.value = readFallbackToken()
            }
            _isReady.value = true
        }
    }

    override fun getToken(): String? = _tokenFlow.value

    override fun updateToken(token: String?) {
        val normalized = token?.takeIf { it.isNotBlank() }
        _tokenFlow.value = normalized
        val store = resolvedKSafe ?: ksafeProvider().also { resolvedKSafe = it }
        val savedToKSafe = if (store != null) {
            runCatching {
                if (normalized == null) {
                    store.deleteDirect(KEY_AUTH_TOKEN)
                } else {
                    store.putDirect(KEY_AUTH_TOKEN, normalized)
                }
                true
            }.getOrDefault(false)
        } else {
            false
        }
        if (!savedToKSafe || normalized == null) {
            writeFallbackToken(normalized)
        }
    }

    override fun clearToken() {
        updateToken(null)
    }

    override fun onUnauthorized() {
        updateToken(null)
        _unauthorizedEvents.tryEmit(Unit)
    }

    private fun KSafe.readStoredToken(): String? =
        runCatching { getDirect(KEY_AUTH_TOKEN, "").takeIf { it.isNotBlank() } }.getOrNull()

    private companion object {
        const val KEY_AUTH_TOKEN = "auth_token"
    }
}
