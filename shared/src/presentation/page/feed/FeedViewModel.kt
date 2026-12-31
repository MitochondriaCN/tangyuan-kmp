package ink.qingshuige.tangyuan.presentation.page.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.data.api.PostApi
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.data.dto.PostSections
import ink.qingshuige.tangyuan.data.dto.RecommendPostsRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FeedMode(val label: String) {
    RECOMMEND("循秩推荐"),
    WEEKLY("按周漫游"),
    RANDOM("随便看看"),
}

data class FeedUiState(
    val mode: FeedMode = FeedMode.RECOMMEND,
    val categoryBalanced: Boolean = true,
    val weeksAgo: Int = 0,
    val latestNotice: PostResponse? = null,
    val posts: List<PostResponse> = emptyList(),
    val isLoading: Boolean = false,
    val isAppending: Boolean = false,
    val hasMoreRecommend: Boolean = true,
    val errorMessage: String? = null,
)

class FeedViewModel(
    private val postApi: PostApi,
) : ViewModel() {

    private val _state = MutableStateFlow(FeedUiState())
    val state: StateFlow<FeedUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        refreshAll()
    }

    fun refreshAll() {
        loadNotice()
        refreshFeed()
    }

    fun loadNotice() {
        viewModelScope.launch {
            postApi.getLatestNotice().onSuccess { notice ->
                _state.update { it.copy(latestNotice = notice) }
            }
        }
    }

    fun selectMode(mode: FeedMode) {
        if (_state.value.mode == mode) return
        _state.update { it.copy(mode = mode, errorMessage = null) }
        refreshFeed()
    }

    fun toggleCategoryBalanced() {
        _state.update { it.copy(categoryBalanced = !it.categoryBalanced) }
        if (_state.value.mode == FeedMode.RECOMMEND) {
            refreshFeed()
        }
    }

    fun stepWeek(delta: Int) {
        val next = (_state.value.weeksAgo + delta).coerceIn(0, 520)
        if (next == _state.value.weeksAgo) return
        _state.update { it.copy(weeksAgo = next) }
        if (_state.value.mode == FeedMode.WEEKLY) {
            refreshFeed()
        }
    }

    fun refreshFeed() {
        loadJob?.cancel()
        val snapshot = _state.value
        loadJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    isAppending = false,
                    errorMessage = null,
                    hasMoreRecommend = true,
                )
            }
            val result = when (snapshot.mode) {
                FeedMode.RECOMMEND -> postApi.recommend(
                    RecommendPostsRequest(
                        sectionId = PostSections.NORMAL,
                        count = 20,
                        excludePostIds = null,
                        categoryBalanced = snapshot.categoryBalanced,
                    )
                )

                FeedMode.WEEKLY -> postApi.getByWeek(
                    weeksAgo = snapshot.weeksAgo,
                    sectionId = PostSections.NORMAL,
                    count = 20,
                )

                FeedMode.RANDOM -> postApi.getRandom(count = 15)
            }
            result.fold(
                onSuccess = { items ->
                    _state.update {
                        it.copy(
                            posts = items.distinctBy { p -> p.id },
                            isLoading = false,
                            hasMoreRecommend = items.size >= 10,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.userMessage,
                        )
                    }
                },
            )
        }
    }

    fun loadMoreRecommend() {
        val current = _state.value
        if (current.mode != FeedMode.RECOMMEND || current.isLoading || current.isAppending || !current.hasMoreRecommend) {
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isAppending = true, errorMessage = null) }
            val excludeIds = current.posts.map { it.id }.takeLast(2000)
            postApi.recommend(
                RecommendPostsRequest(
                    sectionId = PostSections.NORMAL,
                    count = 20,
                    excludePostIds = excludeIds,
                    categoryBalanced = current.categoryBalanced,
                )
            ).fold(
                onSuccess = { more ->
                    val merged = (current.posts + more).distinctBy { it.id }
                    val addedNew = merged.size > current.posts.size
                    _state.update {
                        it.copy(
                            posts = merged,
                            isAppending = false,
                            hasMoreRecommend = addedNew && more.isNotEmpty(),
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    _state.update {
                        it.copy(
                            isAppending = false,
                            errorMessage = err.userMessage,
                        )
                    }
                },
            )
        }
    }

    fun onPostCreated(post: PostResponse) {
        if (post.isNotice) {
            _state.update { it.copy(latestNotice = post) }
        } else {
            _state.update { state ->
                state.copy(posts = (listOf(post) + state.posts).distinctBy { it.id })
            }
        }
    }

    fun onPostDeleted(postId: Long) {
        _state.update { state ->
            state.copy(
                posts = state.posts.filterNot { it.id == postId },
                latestNotice = state.latestNotice?.takeUnless { it.id == postId },
            )
        }
    }
}
