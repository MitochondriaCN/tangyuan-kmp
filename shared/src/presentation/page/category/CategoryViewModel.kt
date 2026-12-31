package ink.qingshuige.tangyuan.presentation.page.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.core.pagination.PagedState
import ink.qingshuige.tangyuan.core.pagination.PaginationController
import ink.qingshuige.tangyuan.data.api.CategoryApi
import ink.qingshuige.tangyuan.data.api.PostApi
import ink.qingshuige.tangyuan.data.dto.CategoryResponse
import ink.qingshuige.tangyuan.data.dto.CategoryStatsResponse
import ink.qingshuige.tangyuan.data.dto.CreateCategoryRequest
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.data.dto.UpdateCategoryRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryUiState(
    val categories: PagedState<CategoryResponse> = PagedState(),
    val selectedCategory: CategoryResponse? = null,
    val selectedStats: CategoryStatsResponse? = null,
    val posts: PagedState<PostResponse> = PagedState(),
    val adminActionError: String? = null,
    val isSubmittingAdminAction: Boolean = false,
)

class CategoryViewModel(
    private val categoryApi: CategoryApi,
    private val postApi: PostApi,
) : ViewModel() {

    private val _state = MutableStateFlow(CategoryUiState())
    val state: StateFlow<CategoryUiState> = _state.asStateFlow()

    private val categoryPager = PaginationController<CategoryResponse>(
        scope = viewModelScope,
        pageSize = 50,
        getKey = { it.id },
        fetchPage = { query -> categoryApi.list(query) },
        onStateChange = { paged ->
            _state.update { current ->
                val updatedSelected = current.selectedCategory?.let { sel ->
                    paged.items.find { it.id == sel.id }
                }
                current.copy(
                    categories = paged,
                    selectedCategory = updatedSelected,
                )
            }
        },
    )

    private var postPager: PaginationController<PostResponse>? = null

    init {
        refreshCategories()
    }

    fun refreshCategories() {
        categoryPager.refresh()
    }

    fun loadMoreCategories() {
        categoryPager.loadNextPage()
    }

    fun selectCategory(category: CategoryResponse) {
        if (_state.value.selectedCategory?.id == category.id) return
        _state.update {
            it.copy(
                selectedCategory = category,
                selectedStats = null,
                posts = PagedState(),
            )
        }
        loadCategoryStats(category.id)
        bindAndLoadPosts(category.id)
    }

    fun selectCategoryById(categoryId: Long) {
        val existing = _state.value.categories.items.find { it.id == categoryId }
        if (existing != null) {
            selectCategory(existing)
            return
        }
        viewModelScope.launch {
            categoryApi.getById(categoryId).onSuccess { category ->
                selectCategory(category)
            }
        }
    }

    fun clearSelection() {
        _state.update { it.copy(selectedCategory = null, selectedStats = null) }
    }

    fun refreshSelectedPosts() {
        val id = _state.value.selectedCategory?.id ?: return
        loadCategoryStats(id)
        postPager?.refresh() ?: bindAndLoadPosts(id)
    }

    fun loadMorePosts() {
        postPager?.loadNextPage()
    }

    fun retryPosts() {
        postPager?.retry()
    }

    fun onPostCreated(post: PostResponse) {
        if (_state.value.selectedCategory?.id == post.categoryId) {
            postPager?.prependItem(post)
            loadCategoryStats(post.categoryId)
        }
    }

    fun onPostDeleted(postId: Long) {
        postPager?.removeItems { it.id == postId }
        _state.value.selectedCategory?.id?.let(::loadCategoryStats)
    }

    fun createCategory(name: String, description: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmittingAdminAction = true, adminActionError = null) }
            categoryApi.create(CreateCategoryRequest(name = name.trim(), description = description.trim())).fold(
                onSuccess = { created ->
                    _state.update { it.copy(isSubmittingAdminAction = false) }
                    categoryPager.prependItem(created)
                    selectCategory(created)
                    onSuccess()
                },
                onFailure = { err ->
                    _state.update { it.copy(isSubmittingAdminAction = false, adminActionError = err.userMessage) }
                },
            )
        }
    }

    fun updateCategory(id: Long, name: String, description: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmittingAdminAction = true, adminActionError = null) }
            categoryApi.update(id, UpdateCategoryRequest(name = name.trim(), description = description.trim())).fold(
                onSuccess = { updated ->
                    _state.update { current ->
                        current.copy(
                            isSubmittingAdminAction = false,
                            selectedCategory = if (current.selectedCategory?.id == id) updated else current.selectedCategory,
                        )
                    }
                    categoryPager.updateItems { items -> items.map { if (it.id == id) updated else it } }
                    onSuccess()
                },
                onFailure = { err ->
                    _state.update { it.copy(isSubmittingAdminAction = false, adminActionError = err.userMessage) }
                },
            )
        }
    }

    fun deleteCategory(id: Long, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmittingAdminAction = true, adminActionError = null) }
            categoryApi.delete(id).fold(
                onSuccess = {
                    categoryPager.removeItems { it.id == id }
                    _state.update { current ->
                        current.copy(
                            isSubmittingAdminAction = false,
                            selectedCategory = current.selectedCategory?.takeUnless { it.id == id },
                            selectedStats = if (current.selectedCategory?.id == id) null else current.selectedStats,
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _state.update { it.copy(isSubmittingAdminAction = false, adminActionError = err.userMessage) }
                },
            )
        }
    }

    fun clearAdminError() {
        _state.update { it.copy(adminActionError = null) }
    }

    private fun loadCategoryStats(categoryId: Long) {
        viewModelScope.launch {
            categoryApi.getStats(categoryId).onSuccess { stats ->
                if (_state.value.selectedCategory?.id == categoryId) {
                    _state.update { it.copy(selectedStats = stats) }
                }
            }
        }
    }

    private fun bindAndLoadPosts(categoryId: Long) {
        postPager?.reset()
        val pager = PaginationController<PostResponse>(
            scope = viewModelScope,
            pageSize = 20,
            getKey = { it.id },
            fetchPage = { query -> postApi.listByCategory(categoryId, query) },
            onStateChange = { paged ->
                _state.update { it.copy(posts = paged) }
            },
        )
        postPager = pager
        pager.refresh()
    }
}
