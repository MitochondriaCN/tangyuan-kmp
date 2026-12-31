package ink.qingshuige.tangyuan.presentation.page.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.core.pagination.PagedState
import ink.qingshuige.tangyuan.core.pagination.PaginationController
import ink.qingshuige.tangyuan.core.session.SessionStore
import ink.qingshuige.tangyuan.data.api.HealthApi
import ink.qingshuige.tangyuan.data.api.ImageApi
import ink.qingshuige.tangyuan.data.api.PostApi
import ink.qingshuige.tangyuan.data.api.SettingsApi
import ink.qingshuige.tangyuan.data.api.SocialApi
import ink.qingshuige.tangyuan.data.api.UserApi
import ink.qingshuige.tangyuan.data.dto.ChangePasswordRequest
import ink.qingshuige.tangyuan.data.dto.FollowStatsResponse
import ink.qingshuige.tangyuan.data.dto.ImageUploadSettingsDto
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.data.dto.UpdateProfileRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

data class HealthStatusUi(
    val isChecking: Boolean = false,
    val isReachable: Boolean? = null,
    val serverTime: String? = null,
    val latencyMillis: Long? = null,
    val errorMessage: String? = null,
)

data class MeUiState(
    val followStats: FollowStatsResponse? = null,
    val myPosts: PagedState<PostResponse> = PagedState(),
    val health: HealthStatusUi = HealthStatusUi(),
    val imageUploadSettings: ImageUploadSettingsDto? = null,
    val isLoadingSettings: Boolean = false,
    val isSubmittingAction: Boolean = false,
    val actionMessage: String? = null,
    val actionError: String? = null,
)

class MeViewModel(
    private val sessionStore: SessionStore,
    private val userApi: UserApi,
    private val socialApi: SocialApi,
    private val postApi: PostApi,
    private val imageApi: ImageApi,
    private val settingsApi: SettingsApi,
    private val healthApi: HealthApi,
    private val baseUrlProvider: ApiBaseUrlProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(MeUiState())
    val state: StateFlow<MeUiState> = _state.asStateFlow()

    private var boundUserId: Long? = null
    private var postsPager: PaginationController<PostResponse>? = null

    init {
        checkHealth()
    }

    fun bindUser(userId: Long?) {
        if (userId == null) {
            boundUserId = null
            postsPager?.reset()
            postsPager = null
            _state.update { it.copy(followStats = null, myPosts = PagedState()) }
            return
        }
        if (boundUserId == userId) return
        boundUserId = userId
        refreshUserDetails(userId)
    }

    fun refreshUserDetails(userId: Long? = boundUserId) {
        val uid = userId ?: return
        viewModelScope.launch {
            socialApi.getStats(uid).onSuccess { stats ->
                _state.update { it.copy(followStats = stats) }
            }
        }
        postsPager?.reset()
        postsPager = PaginationController<PostResponse>(
            scope = viewModelScope,
            pageSize = 20,
            getKey = { it.id },
            fetchPage = { query -> postApi.listByUser(uid, query) },
            onStateChange = { paged -> _state.update { it.copy(myPosts = paged) } },
        ).also { it.refresh() }
    }

    fun loadMorePosts() {
        postsPager?.loadNextPage()
    }

    fun retryPosts() {
        postsPager?.retry()
    }

    fun onPostCreated(post: PostResponse) {
        if (boundUserId == post.authorId) {
            postsPager?.prependItem(post)
        }
    }

    fun onPostDeleted(postId: Long) {
        postsPager?.removeItems { it.id == postId }
    }

    fun checkHealth() {
        viewModelScope.launch {
            _state.update { it.copy(health = HealthStatusUi(isChecking = true)) }
            val start = Clock.System.now().toEpochMilliseconds()
            healthApi.check().fold(
                onSuccess = { resp ->
                    val elapsed = (Clock.System.now().toEpochMilliseconds() - start).coerceAtLeast(0L)
                    _state.update {
                        it.copy(
                            health = HealthStatusUi(
                                isChecking = false,
                                isReachable = true,
                                serverTime = resp.serverTime,
                                latencyMillis = elapsed,
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            health = HealthStatusUi(
                                isChecking = false,
                                isReachable = false,
                                errorMessage = err.userMessage,
                            )
                        )
                    }
                },
            )
        }
    }

    fun updateApiBaseUrl(rawUrl: String): Boolean {
        val ok = baseUrlProvider.updateBaseUrl(rawUrl)
        if (ok) {
            checkHealth()
            sessionStore.refreshSession()
            boundUserId?.let(::refreshUserDetails)
        }
        return ok
    }

    fun resetApiBaseUrl() {
        baseUrlProvider.resetToDefault()
        checkHealth()
        sessionStore.refreshSession()
        boundUserId?.let(::refreshUserDetails)
    }

    suspend fun uploadAvatar(fileName: String, bytes: ByteArray, contentType: String?): Result<String> =
        imageApi.upload(fileName, bytes, contentType).map { it.guid }

    fun updateProfile(
        request: UpdateProfileRequest,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmittingAction = true, actionError = null, actionMessage = null) }
            userApi.updateMe(request).fold(
                onSuccess = { updated ->
                    sessionStore.updateProfileLocally(updated)
                    _state.update { it.copy(isSubmittingAction = false, actionMessage = "资料已更新") }
                    onSuccess()
                },
                onFailure = { err ->
                    _state.update { it.copy(isSubmittingAction = false, actionError = err.userMessage) }
                },
            )
        }
    }

    fun changeEmail(
        email: String,
        currentPassword: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmittingAction = true, actionError = null, actionMessage = null) }
            userApi.changeEmail(
                ink.qingshuige.tangyuan.data.dto.ChangeEmailRequest(email.trim(), currentPassword),
            ).fold(
                onSuccess = { updated ->
                    sessionStore.updateProfileLocally(updated)
                    _state.update { it.copy(isSubmittingAction = false, actionMessage = "邮箱已更新") }
                    onSuccess()
                },
                onFailure = { err ->
                    _state.update { it.copy(isSubmittingAction = false, actionError = err.userMessage) }
                },
            )
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmittingAction = true, actionError = null, actionMessage = null) }
            userApi.changePassword(ChangePasswordRequest(currentPassword, newPassword)).fold(
                onSuccess = {
                    _state.update { it.copy(isSubmittingAction = false, actionMessage = "密码已修改") }
                    onSuccess()
                },
                onFailure = { err ->
                    _state.update { it.copy(isSubmittingAction = false, actionError = err.userMessage) }
                },
            )
        }
    }

    fun deleteAccount(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmittingAction = true, actionError = null) }
            userApi.deleteMe().fold(
                onSuccess = {
                    _state.update { it.copy(isSubmittingAction = false) }
                    sessionStore.logout()
                    onSuccess()
                },
                onFailure = { err ->
                    _state.update { it.copy(isSubmittingAction = false, actionError = err.userMessage) }
                },
            )
        }
    }

    fun loadImageUploadSettings() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingSettings = true, actionError = null) }
            settingsApi.getImageUploadSettings().fold(
                onSuccess = { dto ->
                    _state.update { it.copy(isLoadingSettings = false, imageUploadSettings = dto) }
                },
                onFailure = { err ->
                    _state.update { it.copy(isLoadingSettings = false, actionError = err.userMessage) }
                },
            )
        }
    }

    fun saveImageUploadSettings(
        maxFileSizeBytes: Long,
        maxUploadsPerDay: Int,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmittingAction = true, actionError = null) }
            settingsApi.updateImageUploadSettings(
                ImageUploadSettingsDto(
                    maxFileSizeBytes = maxFileSizeBytes,
                    maxUploadsPerDay = maxUploadsPerDay,
                )
            ).fold(
                onSuccess = { saved ->
                    _state.update {
                        it.copy(
                            isSubmittingAction = false,
                            imageUploadSettings = saved,
                            actionMessage = "图片上传配置已保存",
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _state.update { it.copy(isSubmittingAction = false, actionError = err.userMessage) }
                },
            )
        }
    }

    fun clearFeedback() {
        _state.update { it.copy(actionError = null, actionMessage = null) }
    }
}
