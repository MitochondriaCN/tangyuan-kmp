package ink.qingshuige.tangyuan.presentation.page.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.time.toFriendlyTime
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.presentation.component.EmptyStateCard
import ink.qingshuige.tangyuan.presentation.component.PaginatedLazyColumn
import ink.qingshuige.tangyuan.presentation.component.PostCard
import ink.qingshuige.tangyuan.presentation.component.UserAvatar
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchPage(
    viewModel: SearchViewModel,
    onOpenPost: (PostResponse) -> Unit,
    onOpenPostById: (Long) -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenCategory: (Long) -> Unit,
    onOpenImage: (String) -> Unit,
    baseUrlProvider: ApiBaseUrlProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        title = { Text("探索与搜索", fontWeight = FontWeight.Bold) },
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OutlinedTextField(
                            value = state.keyword,
                            onValueChange = viewModel::onKeywordChange,
                            placeholder = { Text("搜索帖子正文、用户昵称或评论内容...") },
                            singleLine = true,
                            leadingIcon = { Icon(Lucide.Search, contentDescription = null) },
                            trailingIcon = {
                                Row {
                                    if (state.keyword.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onKeywordChange("") }) {
                                            Icon(Lucide.X, contentDescription = "清空")
                                        }
                                    }
                                    IconButton(
                                        onClick = viewModel::submitSearch,
                                        enabled = state.keyword.isNotBlank(),
                                    ) {
                                        Icon(
                                            Lucide.Search,
                                            contentDescription = "执行搜索",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SearchScope.entries.forEach { scope ->
                                FilterChip(
                                    selected = state.scope == scope,
                                    onClick = { viewModel.selectScope(scope) },
                                    label = { Text(scope.label) },
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (state.submittedKeyword.isBlank()) {
                Box(
                    modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyStateCard(
                        icon = Lucide.Search,
                        title = "搜索糖原社区",
                        subtitle = "输入关键词并回车，支持对帖子、用户和评论进行模糊检索。",
                    )
                }
            } else {
                when (state.scope) {
                    SearchScope.POSTS -> {
                        PaginatedLazyColumn(
                            pagedState = state.posts,
                            itemKey = { it.id },
                            onLoadMore = viewModel::loadMore,
                            onRetry = viewModel::retry,
                            modifier = Modifier.widthIn(max = 860.dp),
                            contentPadding = PaddingValues(16.dp),
                            emptyContent = {
                                EmptyStateCard(
                                    icon = Lucide.Search,
                                    title = "没有找到相关帖子",
                                    subtitle = "尝试更换关键词「${state.submittedKeyword}」再次搜索。",
                                )
                            },
                        ) { post ->
                            PostCard(
                                post = post,
                                baseUrlProvider = baseUrlProvider,
                                onPostClick = { onOpenPost(post) },
                                onAuthorClick = onOpenUser,
                                onCategoryClick = onOpenCategory,
                                onImageClick = onOpenImage,
                            )
                        }
                    }

                    SearchScope.USERS -> {
                        PaginatedLazyColumn(
                            pagedState = state.users,
                            itemKey = { it.id },
                            onLoadMore = viewModel::loadMore,
                            onRetry = viewModel::retry,
                            modifier = Modifier.widthIn(max = 860.dp),
                            contentPadding = PaddingValues(16.dp),
                            emptyContent = {
                                EmptyStateCard(
                                    icon = Lucide.Search,
                                    title = "没有找到相关用户",
                                    subtitle = "尝试更换昵称关键词再次搜索。",
                                )
                            },
                        ) { user ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUser(user.id) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    UserAvatar(
                                        nickname = user.nickname,
                                        avatarGuid = user.avatarGuid,
                                        baseUrlProvider = baseUrlProvider,
                                        size = 44.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = user.nickname,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = user.bio?.takeIf { it.isNotBlank() } ?: "这位朋友很低调，还没有写简介",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SearchScope.COMMENTS -> {
                        PaginatedLazyColumn(
                            pagedState = state.comments,
                            itemKey = { it.id },
                            onLoadMore = viewModel::loadMore,
                            onRetry = viewModel::retry,
                            modifier = Modifier.widthIn(max = 860.dp),
                            contentPadding = PaddingValues(16.dp),
                            emptyContent = {
                                EmptyStateCard(
                                    icon = Lucide.Search,
                                    title = "没有找到相关评论",
                                    subtitle = "尝试更换关键词再次搜索。",
                                )
                            },
                        ) { comment ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPostById(comment.postId) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        UserAvatar(
                                            nickname = comment.authorNickname,
                                            avatarGuid = comment.authorAvatarGuid,
                                            baseUrlProvider = baseUrlProvider,
                                            size = 28.dp,
                                            onClick = { onOpenUser(comment.authorId) },
                                        )
                                        Text(
                                            text = comment.authorNickname,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = comment.createdAt.toFriendlyTime(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = comment.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "点击查看所属帖子 #${comment.postId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
