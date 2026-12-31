package ink.qingshuige.tangyuan.presentation.page.category

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.FolderPlus
import com.composables.icons.lucide.Hash
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PenLine
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Trash2
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.session.SessionState
import ink.qingshuige.tangyuan.data.dto.CategoryResponse
import ink.qingshuige.tangyuan.data.dto.CategoryStatsResponse
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.presentation.component.ConfirmDeleteDialog
import ink.qingshuige.tangyuan.presentation.component.EmptyStateCard
import ink.qingshuige.tangyuan.presentation.component.PaginatedLazyColumn
import ink.qingshuige.tangyuan.presentation.component.PostCard
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPage(
    viewModel: CategoryViewModel,
    session: SessionState,
    onOpenPost: (PostResponse) -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenImage: (String) -> Unit,
    onComposeInCategory: (Long) -> Unit,
    baseUrlProvider: ApiBaseUrlProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryResponse?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryResponse?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                CategoryListPane(
                    state = state,
                    isAdmin = session.isAdmin,
                    onRefresh = { viewModel.refreshCategories() },
                    onLoadMore = { viewModel.loadMoreCategories() },
                    onSelect = { viewModel.selectCategory(it) },
                    onCreateClick = {
                        viewModel.clearAdminError()
                        showCreateDialog = true
                    },
                    onEditClick = {
                        viewModel.clearAdminError()
                        editingCategory = it
                    },
                    onDeleteClick = {
                        viewModel.clearAdminError()
                        deletingCategory = it
                    },
                    modifier = Modifier.width(340.dp).fillMaxHeight(),
                )
                VerticalDivider()
                val selected = state.selectedCategory
                if (selected == null) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyStateCard(
                            icon = Lucide.Hash,
                            title = "选择一个领域",
                            subtitle = "点击左侧任意领域查看帖子列表与活跃统计。",
                        )
                    }
                } else {
                    CategoryDetailPane(
                        category = selected,
                        stats = state.selectedStats,
                        postsState = state.posts,
                        showBackButton = false,
                        onBack = {},
                        onRefresh = { viewModel.refreshSelectedPosts() },
                        onLoadMore = { viewModel.loadMorePosts() },
                        onRetry = { viewModel.retryPosts() },
                        onCompose = { onComposeInCategory(selected.id) },
                        onOpenPost = onOpenPost,
                        onOpenUser = onOpenUser,
                        onOpenImage = onOpenImage,
                        baseUrlProvider = baseUrlProvider,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        } else {
            val selected = state.selectedCategory
            if (selected == null) {
                CategoryListPane(
                    state = state,
                    isAdmin = session.isAdmin,
                    onRefresh = { viewModel.refreshCategories() },
                    onLoadMore = { viewModel.loadMoreCategories() },
                    onSelect = { viewModel.selectCategory(it) },
                    onCreateClick = {
                        viewModel.clearAdminError()
                        showCreateDialog = true
                    },
                    onEditClick = {
                        viewModel.clearAdminError()
                        editingCategory = it
                    },
                    onDeleteClick = {
                        viewModel.clearAdminError()
                        deletingCategory = it
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CategoryDetailPane(
                    category = selected,
                    stats = state.selectedStats,
                    postsState = state.posts,
                    showBackButton = true,
                    onBack = { viewModel.clearSelection() },
                    onRefresh = { viewModel.refreshSelectedPosts() },
                    onLoadMore = { viewModel.loadMorePosts() },
                    onRetry = { viewModel.retryPosts() },
                    onCompose = { onComposeInCategory(selected.id) },
                    onOpenPost = onOpenPost,
                    onOpenUser = onOpenUser,
                    onOpenImage = onOpenImage,
                    baseUrlProvider = baseUrlProvider,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (showCreateDialog) {
        CategoryFormDialog(
            title = "新建领域",
            initialName = "",
            initialDescription = "",
            isSubmitting = state.isSubmittingAdminAction,
            errorMessage = state.adminActionError,
            onDismiss = { showCreateDialog = false },
            onSubmit = { name, desc ->
                viewModel.createCategory(name, desc) { showCreateDialog = false }
            },
        )
    }

    editingCategory?.let { target ->
        CategoryFormDialog(
            title = "编辑领域",
            initialName = target.name,
            initialDescription = target.description,
            isSubmitting = state.isSubmittingAdminAction,
            errorMessage = state.adminActionError,
            onDismiss = { editingCategory = null },
            onSubmit = { name, desc ->
                viewModel.updateCategory(target.id, name, desc) { editingCategory = null }
            },
        )
    }

    deletingCategory?.let { target ->
        ConfirmDeleteDialog(
            title = "删除领域",
            message = "确定要删除领域「${target.name}」吗？（仅空领域可被删除）",
            isDeleting = state.isSubmittingAdminAction,
            errorMessage = state.adminActionError,
            onConfirm = {
                viewModel.deleteCategory(target.id) { deletingCategory = null }
            },
            onDismiss = { deletingCategory = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryListPane(
    state: CategoryUiState,
    isAdmin: Boolean,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onSelect: (CategoryResponse) -> Unit,
    onCreateClick: () -> Unit,
    onEditClick: (CategoryResponse) -> Unit,
    onDeleteClick: (CategoryResponse) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("社区领域", fontWeight = FontWeight.Bold) },
                actions = {
                    if (isAdmin) {
                        IconButton(onClick = onCreateClick) {
                            Icon(Lucide.FolderPlus, contentDescription = "新建领域")
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Lucide.RefreshCw, contentDescription = "刷新领域")
                    }
                },
            )
        },
    ) { innerPadding ->
        PaginatedLazyColumn(
            pagedState = state.categories,
            itemKey = { it.id },
            onLoadMore = onLoadMore,
            onRetry = onRefresh,
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            emptyContent = {
                EmptyStateCard(
                    icon = Lucide.Hash,
                    title = "暂无领域",
                    subtitle = if (isAdmin) "点击右上角图标创建第一个社区领域。" else "管理员尚未创建社区领域。",
                )
            },
        ) { category ->
            val isSelected = state.selectedCategory?.id == category.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(category) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                ),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    },
                ),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "# ${category.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (category.description.isNotBlank()) {
                            Text(
                                text = category.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (isAdmin) {
                        IconButton(onClick = { onEditClick(category) }, modifier = Modifier.size(32.dp)) {
                            Icon(Lucide.Pencil, contentDescription = "编辑领域", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onDeleteClick(category) }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Lucide.Trash2,
                                contentDescription = "删除领域",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDetailPane(
    category: CategoryResponse,
    stats: CategoryStatsResponse?,
    postsState: ink.qingshuige.tangyuan.core.pagination.PagedState<PostResponse>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onCompose: () -> Unit,
    onOpenPost: (PostResponse) -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenImage: (String) -> Unit,
    baseUrlProvider: ApiBaseUrlProvider,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("# ${category.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Lucide.ArrowLeft, contentDescription = "返回领域列表")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onCompose) {
                        Icon(Lucide.PenLine, contentDescription = "在此领域发帖")
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Lucide.RefreshCw, contentDescription = "刷新帖子")
                    }
                },
            )
        },
    ) { innerPadding ->
        PaginatedLazyColumn(
            pagedState = postsState,
            itemKey = { it.id },
            onLoadMore = onLoadMore,
            onRetry = onRetry,
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            headerContent = {
                item(key = "__cat_header_${category.id}__") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (category.description.isNotBlank()) {
                                Text(
                                    text = category.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            stats?.let { s ->
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    StatPill(label = "总帖数", value = s.totalPostCount.toString())
                                    StatPill(label = "24 小时", value = s.last24HoursPostCount.toString())
                                    StatPill(label = "近 7 天", value = s.last7DaysPostCount.toString())
                                }
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 12.dp))
                }
            },
            emptyContent = {
                EmptyStateCard(
                    icon = Lucide.PenLine,
                    title = "该领域还没有帖子",
                    subtitle = "成为第一个在「${category.name}」发声的人吧。",
                    action = {
                        FilledTonalButton(onClick = onCompose) {
                            Text("发第一条帖")
                        }
                    },
                )
            },
        ) { post ->
            PostCard(
                post = post,
                baseUrlProvider = baseUrlProvider,
                onPostClick = { onOpenPost(post) },
                onAuthorClick = onOpenUser,
                onImageClick = onOpenImage,
            )
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryFormDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (name: String, description: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 50) name = it; localError = null },
                    label = { Text("领域名称（1-50 字）") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 500) description = it },
                    label = { Text("领域简介（最多 500 字）") },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                (localError ?: errorMessage)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        localError = "领域名称不能为空"
                    } else {
                        onSubmit(name, description)
                    }
                },
                enabled = !isSubmitting,
            ) {
                Text(if (isSubmitting) "保存中..." else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("取消")
            }
        },
    )
}
