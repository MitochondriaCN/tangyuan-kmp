package ink.qingshuige.tangyuan.core.session

import ink.qingshuige.tangyuan.core.network.TokenProvider
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.data.api.AuthApi
import ink.qingshuige.tangyuan.data.api.NotificationApi
import ink.qingshuige.tangyuan.data.api.UserApi
import ink.qingshuige.tangyuan.data.dto.LoginResponse
import ink.qingshuige.tangyuan.data.dto.UserProfileDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionState(
    val isReady: Boolean = false,
    val isAuthenticated: Boolean = false,
    val profile: UserProfileDto? = null,
    val capabilities: Map<String, Boolean> = emptyMap(),
    val unreadNotificationCount: Long = 0L,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
) {
    val canModerate: Boolean
        get() = capabilities["Moderator"] == true ||
            capabilities["Admin"] == true ||
            profile?.role.equals("Moderator", ignoreCase = true) ||
            profile?.role.equals("Admin", ignoreCase = true)

    val isAdmin: Boolean
        get() = capabilities["Admin"] == true ||
            profile?.role.equals("Admin", ignoreCase = true)
}

class SessionStore(
    private val authApi: AuthApi,
    private val userApi: UserApi,
    private val notificationApi: NotificationApi,
    private val tokenProvider: TokenProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        scope.launch {
            tokenProvider.awaitReady()
            _state.update { it.copy(isReady = true) }
            tokenProvider.tokenFlow.collect { token ->
                if (token == null) {
                    _state.update {
                        SessionState(isReady = true, isAuthenticated = false)
                    }
                } else {
                    _state.update { it.copy(isReady = true, isAuthenticated = true) }
                    refreshSession()
                }
            }
        }
    }

    fun applyLogin(response: LoginResponse) {
        _state.update {
            it.copy(
                isReady = true,
                isAuthenticated = true,
                profile = response.user,
                isLoading = false,
                errorMessage = null,
            )
        }
        tokenProvider.updateToken(response.accessToken)
    }

    fun updateProfileLocally(profile: UserProfileDto) {
        _state.update { it.copy(profile = profile) }
    }

    fun updateUnreadCountLocally(count: Long) {
        _state.update { it.copy(unreadNotificationCount = count.coerceAtLeast(0L)) }
    }

    fun refreshUnreadCount() {
        if (tokenProvider.getToken() == null) return
        scope.launch {
            notificationApi.getUnreadCount().onSuccess { resp ->
                _state.update { it.copy(unreadNotificationCount = resp.unreadCount) }
            }
        }
    }

    fun refreshSession() {
        if (tokenProvider.getToken() == null) {
            _state.update { SessionState(isReady = true, isAuthenticated = false) }
            return
        }
        scope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                coroutineScope {
                    val profileDeferred = async { userApi.getMe() }
                    val capsDeferred = async { authApi.getCapabilities() }
                    val unreadDeferred = async { notificationApi.getUnreadCount() }

                    val profileResult = profileDeferred.await()
                    val capsResult = capsDeferred.await()
                    val unreadResult = unreadDeferred.await()

                    if (tokenProvider.getToken() == null) {
                        _state.update { SessionState(isReady = true, isAuthenticated = false) }
                        return@coroutineScope
                    }

                    profileResult.fold(
                        onSuccess = { profile ->
                            _state.update { current ->
                                current.copy(
                                    isReady = true,
                                    isAuthenticated = true,
                                    profile = profile,
                                    capabilities = capsResult.getOrNull()?.capabilities ?: current.capabilities,
                                    unreadNotificationCount = unreadResult.getOrNull()?.unreadCount
                                        ?: current.unreadNotificationCount,
                                    isLoading = false,
                                    errorMessage = null,
                                )
                            }
                        },
                        onFailure = { error ->
                            if (error is CancellationException) throw error
                            _state.update { current ->
                                current.copy(
                                    isLoading = false,
                                    capabilities = capsResult.getOrNull()?.capabilities ?: current.capabilities,
                                    unreadNotificationCount = unreadResult.getOrNull()?.unreadCount
                                        ?: current.unreadNotificationCount,
                                    errorMessage = if (current.profile == null) error.userMessage else null,
                                )
                            }
                        },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun logout() {
        tokenProvider.clearToken()
        _state.update { SessionState(isReady = true, isAuthenticated = false) }
    }
}
