package ink.qingshuige.tangyuan.presentation.page.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ink.qingshuige.tangyuan.core.pagination.PagedState
import ink.qingshuige.tangyuan.core.pagination.PaginationController
import ink.qingshuige.tangyuan.data.api.SearchApi
import ink.qingshuige.tangyuan.data.dto.CommentResponse
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.data.dto.PublicUserDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SearchScope(val label: String) {
    POSTS("帖子"),
    USERS("用户"),
    COMMENTS("评论"),
}

data class SearchUiState(
    val keyword: String = "",
    val submittedKeyword: String = "",
    val scope: SearchScope = SearchScope.POSTS,
    val posts: PagedState<PostResponse> = PagedState(),
    val users: PagedState<PublicUserDto> = PagedState(),
    val comments: PagedState<CommentResponse> = PagedState(),
)

class SearchViewModel(
    private val searchApi: SearchApi,
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var postPager: PaginationController<PostResponse>? = null
    private var userPager: PaginationController<PublicUserDto>? = null
    private var commentPager: PaginationController<CommentResponse>? = null

    fun onKeywordChange(value: String) {
        if (value.length <= 100) {
            _state.update { it.copy(keyword = value) }
        }
    }

    fun selectScope(scope: SearchScope) {
        if (_state.value.scope == scope) return
        _state.update { it.copy(scope = scope) }
        val activeKeyword = _state.value.submittedKeyword
        if (activeKeyword.isNotBlank()) {
            triggerScopeSearch(activeKeyword, scope)
        }
    }

    fun submitSearch() {
        val trimmed = _state.value.keyword.trim()
        if (trimmed.isEmpty()) return
        _state.update { it.copy(submittedKeyword = trimmed) }
        triggerScopeSearch(trimmed, _state.value.scope)
    }

    fun loadMore() {
        when (_state.value.scope) {
            SearchScope.POSTS -> postPager?.loadNextPage()
            SearchScope.USERS -> userPager?.loadNextPage()
            SearchScope.COMMENTS -> commentPager?.loadNextPage()
        }
    }

    fun retry() {
        when (_state.value.scope) {
            SearchScope.POSTS -> postPager?.retry()
            SearchScope.USERS -> userPager?.retry()
            SearchScope.COMMENTS -> commentPager?.retry()
        }
    }

    private fun triggerScopeSearch(keyword: String, scope: SearchScope) {
        when (scope) {
            SearchScope.POSTS -> {
                postPager?.reset()
                postPager = PaginationController<PostResponse>(
                    scope = viewModelScope,
                    pageSize = 20,
                    getKey = { it.id },
                    fetchPage = { query -> searchApi.searchPosts(keyword, query) },
                    onStateChange = { paged -> _state.update { it.copy(posts = paged) } },
                ).also { it.refresh() }
            }

            SearchScope.USERS -> {
                userPager?.reset()
                userPager = PaginationController<PublicUserDto>(
                    scope = viewModelScope,
                    pageSize = 20,
                    getKey = { it.id },
                    fetchPage = { query -> searchApi.searchUsers(keyword, query) },
                    onStateChange = { paged -> _state.update { it.copy(users = paged) } },
                ).also { it.refresh() }
            }

            SearchScope.COMMENTS -> {
                commentPager?.reset()
                commentPager = PaginationController<CommentResponse>(
                    scope = viewModelScope,
                    pageSize = 20,
                    getKey = { it.id },
                    fetchPage = { query -> searchApi.searchComments(keyword, query) },
                    onStateChange = { paged -> _state.update { it.copy(comments = paged) } },
                ).also { it.refresh() }
            }
        }
    }
}
