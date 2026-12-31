package ink.qingshuige.tangyuan.presentation.page.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.core.pagination.PagedState
import ink.qingshuige.tangyuan.core.pagination.PaginationController
import ink.qingshuige.tangyuan.core.session.SessionStore
import ink.qingshuige.tangyuan.data.api.NotificationApi
import ink.qingshuige.tangyuan.data.dto.NotificationResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationUiState(
    val unreadOnly: Boolean = false,
    val notifications: PagedState<NotificationResponse> = PagedState(),
    val isMarkingAll: Boolean = false,
    val actionError: String? = null,
)

class NotificationViewModel(
    private val notificationApi: NotificationApi,
    private val sessionStore: SessionStore,
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationUiState())
    val state: StateFlow<NotificationUiState> = _state.asStateFlow()

    private var pager: PaginationController<NotificationResponse>? = null

    fun ensureLoaded(isAuthenticated: Boolean) {
        if (!isAuthenticated) {
            pager?.reset()
            _state.update { NotificationUiState() }
            return
        }
        if (pager == null || _state.value.notifications.page == 0) {
            refresh()
        }
    }

    fun setUnreadOnly(unreadOnly: Boolean) {
        if (_state.value.unreadOnly == unreadOnly) return
        _state.update { it.copy(unreadOnly = unreadOnly) }
        refresh()
    }

    fun refresh() {
        val unreadOnly = _state.value.unreadOnly
        pager?.reset()
        pager = PaginationController<NotificationResponse>(
            scope = viewModelScope,
            pageSize = 20,
            getKey = { it.id },
            fetchPage = { query -> notificationApi.list(unreadOnly = unreadOnly, query = query) },
            onStateChange = { paged -> _state.update { it.copy(notifications = paged) } },
        ).also { it.refresh() }
        sessionStore.refreshUnreadCount()
    }

    fun loadMore() {
        pager?.loadNextPage()
    }

    fun retry() {
        pager?.retry()
    }

    fun markAsRead(notification: NotificationResponse) {
        if (notification.isRead) return
        viewModelScope.launch {
            notificationApi.markAsRead(notification.id).fold(
                onSuccess = {
                    if (_state.value.unreadOnly) {
                        pager?.removeItems { it.id == notification.id }
                    } else {
                        pager?.updateItems { items ->
                            items.map { if (it.id == notification.id) it.copy(isRead = true) else it }
                        }
                    }
                    sessionStore.refreshUnreadCount()
                },
                onFailure = { err ->
                    _state.update { it.copy(actionError = err.userMessage) }
                },
            )
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            _state.update { it.copy(isMarkingAll = true, actionError = null) }
            notificationApi.markAllAsRead().fold(
                onSuccess = {
                    _state.update { it.copy(isMarkingAll = false) }
                    if (_state.value.unreadOnly) {
                        pager?.removeItems { true }
                    } else {
                        pager?.updateItems { items -> items.map { it.copy(isRead = true) } }
                    }
                    sessionStore.updateUnreadCountLocally(0L)
                },
                onFailure = { err ->
                    _state.update { it.copy(isMarkingAll = false, actionError = err.userMessage) }
                },
            )
        }
    }
}
