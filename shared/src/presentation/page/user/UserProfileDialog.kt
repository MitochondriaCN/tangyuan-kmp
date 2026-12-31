package ink.qingshuige.tangyuan.presentation.page.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.UserMinus
import com.composables.icons.lucide.UserPlus
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.core.pagination.PaginationController
import ink.qingshuige.tangyuan.core.session.SessionState
import ink.qingshuige.tangyuan.core.time.toFriendlyTime
import ink.qingshuige.tangyuan.data.api.PostApi
import ink.qingshuige.tangyuan.data.api.SocialApi
import ink.qingshuige.tangyuan.data.api.UserApi
import ink.qingshuige.tangyuan.data.dto.FollowStatsResponse
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.data.dto.PublicUserDto
import ink.qingshuige.tangyuan.presentation.component.ConfirmDeleteDialog
import ink.qingshuige.tangyuan.presentation.component.InlineErrorBanner
import ink.qingshuige.tangyuan.presentation.component.PaginatedLazyColumn
import ink.qingshuige.tangyuan.presentation.component.PostCard
import ink.qingshuige.tangyuan.presentation.component.UserAvatar
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private enum class FollowListKind(val title: String) {
    FOLLOWING("正在关注"),
    FOLLOWERS("粉丝列表"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileDialog(
    userId: Long,
    session: SessionState,
    onDismiss: () -> Unit,
    onRequireAuth: () -> Unit,
    onOpenPost: (PostResponse) -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenImage: (String) -> Unit,
    userApi: UserApi = koinInject(),
    socialApi: SocialApi = koinInject(),
    postApi: PostApi = koinInject(),
    baseUrlProvider: ApiBaseUrlProvider = koinInject(),
) {
    val scope = rememberCoroutineScope()
    var user by remember(userId) { mutableStateOf<PublicUserDto?>(null) }
    var stats by remember(userId) { mutableStateOf<FollowStatsResponse?>(null) }
    var isLoading by remember(userId) { mutableStateOf(true) }
    var isTogglingFollow by remember(userId) { mutableStateOf(false) }
    var errorMessage by remember(userId) { mutableStateOf<String?>(null) }

    var followListKind by remember(userId) { mutableStateOf<FollowListKind?>(null) }
    var showAdminDeleteConfirm by remember { mutableStateOf(false) }
    var isDeletingUser by remember { mutableStateOf(false) }

    val postsPager = remember(userId) {
        PaginationController<PostResponse>(
            scope = scope,
            pageSize = 20,
            getKey = { it.id },
            fetchPage = { query -> postApi.listByUser(userId, query) },
        )
    }
    val postsState by postsPager.state.collectAsState()

    fun loadProfile() {
        scope.launch {
            isLoading = true
            errorMessage = null
            userApi.getPublicUser(userId).fold(
                onSuccess = { user = it },
                onFailure = { errorMessage = it.userMessage },
            )
            socialApi.getStats(userId).onSuccess { stats = it }
            isLoading = false
        }
    }

    LaunchedEffect(userId) {
        loadProfile()
        postsPager.refresh()
    }

    fun toggleFollow() {
        if (!session.isAuthenticated) {
            onRequireAuth()
            return
        }
        val currentStats = stats ?: return
        scope.launch {
            isTogglingFollow = true
            errorMessage = null
            val res = if (currentStats.isFollowing) {
                socialApi.unfollow(userId)
            } else {
                socialApi.follow(userId)
            }
            res.fold(
                onSuccess = {
                    val delta = if (currentStats.isFollowing) -1L else 1L
                    stats = currentStats.copy(
                        isFollowing = !currentStats.isFollowing,
                        followerCount = (currentStats.followerCount + delta).coerceAtLeast(0L),
                    )
                },
                onFailure = { errorMessage = it.userMessage },
            )
            isTogglingFollow = false
        }
    }

    val isSelf = session.profile?.id == userId
    val canAdminDelete = session.isAdmin && !isSelf

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.background,
            ) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(user?.nickname ?: "用户主页") },
                            navigationIcon = {
                                IconButton(onClick = onDismiss) {
                                    Icon(Lucide.ArrowLeft, contentDescription = "返回")
                                }
                            },
                            actions = {
                                if (canAdminDelete) {
                                    IconButton(onClick = { showAdminDeleteConfirm = true }) {
                                        Icon(
                                            Lucide.Trash2,
                                            contentDescription = "管理员删除用户",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            },
                        )
                    },
                ) { innerPadding ->
                    PaginatedLazyColumn(
                        pagedState = postsState,
                        itemKey = { it.id },
                        onLoadMore = { postsPager.loadNextPage() },
                        onRetry = { postsPager.retry() },
                        modifier = Modifier.padding(innerPadding),
                        contentPadding = PaddingValues(16.dp),
                        headerContent = {
                            item(key = "__user_profile_card__") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (isLoading && user == null) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator()
                                        }
                                    }
                                    errorMessage?.let {
                                        InlineErrorBanner(message = it, onRetry = ::loadProfile)
                                    }
                                    user?.let { profile ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            ),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                ) {
                                                    UserAvatar(
                                                        nickname = profile.nickname,
                                                        avatarGuid = profile.avatarGuid,
                                                        baseUrlProvider = baseUrlProvider,
                                                        size = 60.dp,
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = profile.nickname,
                                                            style = MaterialTheme.typography.titleLarge,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                        Text(
                                                            text = buildString {
                                                                append("加入于 ${profile.createdAt.toFriendlyTime()}")
                                                                profile.isoRegionName?.takeIf { it.isNotBlank() }?.let {
                                                                    append(" · $it")
                                                                }
                                                            },
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                    if (!isSelf && stats != null) {
                                                        if (stats?.isFollowing == true) {
                                                            OutlinedButton(
                                                                onClick = ::toggleFollow,
                                                                enabled = !isTogglingFollow,
                                                            ) {
                                                                Icon(Lucide.UserMinus, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Text("已关注")
                                                            }
                                                        } else {
                                                            Button(
                                                                onClick = ::toggleFollow,
                                                                enabled = !isTogglingFollow,
                                                            ) {
                                                                Icon(Lucide.UserPlus, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Text("关注")
                                                            }
                                                        }
                                                    }
                                                }

                                                profile.bio?.takeIf { it.isNotBlank() }?.let { bio ->
                                                    Text(
                                                        text = bio,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                    )
                                                }

                                                stats?.let { s ->
                                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                                        TextButton(onClick = { followListKind = FollowListKind.FOLLOWING }) {
                                                            Text("关注 ${s.followingCount}")
                                                        }
                                                        TextButton(onClick = { followListKind = FollowListKind.FOLLOWERS }) {
                                                            Text("粉丝 ${s.followerCount}")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider()
                                    Text(
                                        text = "发布的帖子（${postsState.totalCount}）",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        },
                        emptyContent = {
                            Text(
                                text = "该用户还没有发布帖子",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    ) { post ->
                        PostCard(
                            post = post,
                            baseUrlProvider = baseUrlProvider,
                            onPostClick = { onOpenPost(post) },
                            onAuthorClick = {},
                            onImageClick = onOpenImage,
                        )
                    }
                }
            }
        }
    }

    followListKind?.let { kind ->
        FollowUsersListDialog(
            userId = userId,
            kind = kind,
            onDismiss = { followListKind = null },
            onSelectUser = { selectedId ->
                followListKind = null
                if (selectedId != userId) {
                    onOpenUser(selectedId)
                }
            },
            socialApi = socialApi,
            baseUrlProvider = baseUrlProvider,
        )
    }

    if (showAdminDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "管理员删除用户",
            message = "确定要永久删除用户「${user?.nickname ?: userId}」吗？该操作不可撤销。",
            isDeleting = isDeletingUser,
            onConfirm = {
                scope.launch {
                    isDeletingUser = true
                    userApi.deleteAny(userId).fold(
                        onSuccess = {
                            isDeletingUser = false
                            showAdminDeleteConfirm = false
                            onDismiss()
                        },
                        onFailure = {
                            isDeletingUser = false
                            showAdminDeleteConfirm = false
                            errorMessage = it.userMessage
                        },
                    )
                }
            },
            onDismiss = { showAdminDeleteConfirm = false },
        )
    }
}

@Composable
private fun FollowUsersListDialog(
    userId: Long,
    kind: FollowListKind,
    onDismiss: () -> Unit,
    onSelectUser: (Long) -> Unit,
    socialApi: SocialApi,
    baseUrlProvider: ApiBaseUrlProvider,
) {
    val scope = rememberCoroutineScope()
    val pager = remember(userId, kind) {
        PaginationController<PublicUserDto>(
            scope = scope,
            pageSize = 20,
            getKey = { it.id },
            fetchPage = { query ->
                when (kind) {
                    FollowListKind.FOLLOWING -> socialApi.listFollowing(userId, query)
                    FollowListKind.FOLLOWERS -> socialApi.listFollowers(userId, query)
                }
            },
        )
    }
    val state by pager.state.collectAsState()

    LaunchedEffect(userId, kind) {
        pager.refresh()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(kind.title) },
        text = {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 420.dp)) {
                PaginatedLazyColumn(
                    pagedState = state,
                    itemKey = { it.id },
                    onLoadMore = { pager.loadNextPage() },
                    onRetry = { pager.retry() },
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    emptyContent = {
                        Text(
                            text = if (kind == FollowListKind.FOLLOWING) "暂未关注任何人" else "暂无粉丝",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                ) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectUser(item.id) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UserAvatar(
                            nickname = item.nickname,
                            avatarGuid = item.avatarGuid,
                            baseUrlProvider = baseUrlProvider,
                            size = 36.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.nickname, style = MaterialTheme.typography.titleSmall)
                            item.bio?.takeIf { it.isNotBlank() }?.let {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        },
    )
}
