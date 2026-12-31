package ink.qingshuige.tangyuan.core.pagination

import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.data.dto.PageQuery
import ink.qingshuige.tangyuan.data.dto.PagedResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

data class PagedState<T>(
    val items: List<T> = emptyList(),
    val page: Int = 0,
    val pageSize: Int = 20,
    val totalCount: Long = 0L,
    val hasNextPage: Boolean = false,
    val isRefreshing: Boolean = false,
    val isAppending: Boolean = false,
    val errorMessage: String? = null,
) {
    val isInitialLoading: Boolean
        get() = isRefreshing && items.isEmpty()

    val isEmpty: Boolean
        get() = !isRefreshing && !isAppending && items.isEmpty() && errorMessage == null && page > 0

    val canLoadMore: Boolean
        get() = hasNextPage && !isRefreshing && !isAppending
}

class PaginationController<T>(
    private val scope: CoroutineScope,
    private val pageSize: Int = 20,
    private val getKey: (T) -> Any,
    private val fetchPage: suspend (PageQuery) -> Result<PagedResponse<T>>,
    private val onStateChange: (PagedState<T>) -> Unit = {},
) {
    private enum class RequestType { REFRESH, APPEND }

    private val _state = MutableStateFlow(PagedState<T>(pageSize = pageSize))
    val state: StateFlow<PagedState<T>> = _state.asStateFlow()

    private var activeJob: Job? = null
    private var lastRequest: RequestType = RequestType.REFRESH

    fun refresh() {
        activeJob?.cancel()
        lastRequest = RequestType.REFRESH
        activeJob = scope.launch {
            commit {
                it.copy(
                    isRefreshing = true,
                    isAppending = false,
                    errorMessage = null,
                )
            }

            fetchPage(PageQuery(page = 1, pageSize = pageSize)).fold(
                onSuccess = { resp ->
                    commit {
                        it.copy(
                            items = resp.items.distinctBy(getKey),
                            page = resp.page,
                            pageSize = resp.pageSize,
                            totalCount = resp.totalCount,
                            hasNextPage = resp.hasNextPage,
                            isRefreshing = false,
                            isAppending = false,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    commit {
                        it.copy(
                            isRefreshing = false,
                            errorMessage = error.userMessage,
                        )
                    }
                },
            )
        }
    }

    fun loadNextPage() {
        val current = _state.value
        if (!current.canLoadMore) return
        appendPage(current.page + 1)
    }

    fun retry() {
        val current = _state.value
        if (current.isRefreshing || current.isAppending) return
        if (lastRequest == RequestType.REFRESH || current.page == 0) {
            refresh()
        } else {
            appendPage(current.page + 1)
        }
    }

    fun reset() {
        activeJob?.cancel()
        commit { PagedState(pageSize = pageSize) }
    }

    fun updateItems(transform: (List<T>) -> List<T>) {
        commit { it.copy(items = transform(it.items)) }
    }

    fun prependItem(item: T) {
        commit { state ->
            val merged = (listOf(item) + state.items).distinctBy(getKey)
            val delta = (merged.size - state.items.size).coerceAtLeast(0)
            state.copy(
                items = merged,
                totalCount = state.totalCount + delta,
            )
        }
    }

    fun removeItems(predicate: (T) -> Boolean) {
        commit { state ->
            val remaining = state.items.filterNot(predicate)
            val removedCount = state.items.size - remaining.size
            if (removedCount == 0) {
                state
            } else {
                state.copy(
                    items = remaining,
                    totalCount = (state.totalCount - removedCount).coerceAtLeast(0L),
                )
            }
        }
    }

    private fun appendPage(targetPage: Int) {
        activeJob?.cancel()
        lastRequest = RequestType.APPEND
        activeJob = scope.launch {
            commit {
                it.copy(
                    isAppending = true,
                    errorMessage = null,
                )
            }

            fetchPage(PageQuery(page = targetPage, pageSize = pageSize)).fold(
                onSuccess = { resp ->
                    commit {
                        it.copy(
                            items = (it.items + resp.items).distinctBy(getKey),
                            page = resp.page,
                            pageSize = resp.pageSize,
                            totalCount = resp.totalCount,
                            hasNextPage = resp.hasNextPage,
                            isAppending = false,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    commit {
                        it.copy(
                            isAppending = false,
                            errorMessage = error.userMessage,
                        )
                    }
                },
            )
        }
    }

    private inline fun commit(transform: (PagedState<T>) -> PagedState<T>) {
        onStateChange(_state.updateAndGet(transform))
    }
}
