package ink.qingshuige.tangyuan.presentation.page.notification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.CheckCheck
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.session.SessionState
import ink.qingshuige.tangyuan.core.time.toFriendlyTime
import ink.qingshuige.tangyuan.data.api.CommentApi
import ink.qingshuige.tangyuan.presentation.component.EmptyStateCard
import ink.qingshuige.tangyuan.presentation.component.InlineErrorBanner
import ink.qingshuige.tangyuan.presentation.component.PaginatedLazyColumn
import ink.qingshuige.tangyuan.presentation.component.UserAvatar
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationPage(
    viewModel: NotificationViewModel,
    session: SessionState,
    onRequireAuth: () -> Unit,
    onOpenPostById: (Long) -> Unit,
    onOpenUser: (Long) -> Unit,
    commentApi: CommentApi = koinInject(),
    baseUrlProvider: ApiBaseUrlProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(session.isAuthenticated) {
        viewModel.ensureLoaded(session.isAuthenticated)
    }

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        title = { Text("消息通知", fontWeight = FontWeight.Bold) },
                        actions = {
                            if (session.isAuthenticated) {
                                IconButton(
                                    onClick = viewModel::markAllAsRead,
                                    enabled = !state.isMarkingAll,
                                ) {
                                    Icon(Lucide.CheckCheck, contentDescription = "全部标记已读")
                                }
                                IconButton(onClick = viewModel::refresh) {
                                    Icon(Lucide.RefreshCw, contentDescription = "刷新通知")
                                }
                            }
                        },
                    )
                    if (session.isAuthenticated) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = !state.unreadOnly,
                                onClick = { viewModel.setUnreadOnly(false) },
                                label = { Text("全部通知") },
                            )
                            FilterChip(
                                selected = state.unreadOnly,
                                onClick = { viewModel.setUnreadOnly(true) },
                                label = {
                                    Text(
                                        if (session.unreadNotificationCount > 0) {
                                            "仅未读 (${session.unreadNotificationCount})"
                                        } else {
                                            "仅未读"
                                        }
                                    )
                                },
                            )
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
            if (!session.isAuthenticated) {
                Box(
                    modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyStateCard(
                        icon = Lucide.Bell,
                        title = "登录后查看消息通知",
                        subtitle = "评论、回复、新粉丝与社区公告都会第一时间汇聚在这里。",
                        action = {
                            Button(onClick = onRequireAuth) {
                                Text("立即登录 / 注册")
                            }
                        },
                    )
                }
            } else {
                PaginatedLazyColumn(
                    pagedState = state.notifications,
                    itemKey = { it.id },
                    onLoadMore = viewModel::loadMore,
                    onRetry = viewModel::retry,
                    modifier = Modifier.widthIn(max = 860.dp),
                    contentPadding = PaddingValues(16.dp),
                    headerContent = {
                        state.actionError?.let { err ->
                            item(key = "__notif_err__") {
                                InlineErrorBanner(message = err)
                            }
                        }
                    },
                    emptyContent = {
                        EmptyStateCard(
                            icon = Lucide.Bell,
                            title = if (state.unreadOnly) "没有未读通知" else "暂时还没有通知",
                            subtitle = "去广场参与讨论或关注感兴趣的朋友吧。",
                        )
                    },
                ) { notification ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.markAsRead(notification)
                                when (notification.sourceType) {
                                    "Post" -> onOpenPostById(notification.sourceId)
                                    "User" -> onOpenUser(notification.actorUserId ?: notification.sourceId)
                                    "Comment" -> {
                                        scope.launch {
                                            commentApi.getById(notification.sourceId).onSuccess { c ->
                                                onOpenPostById(c.postId)
                                            }
                                        }
                                    }
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (notification.isRead) {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            },
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (notification.isRead) {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            UserAvatar(
                                nickname = notification.actorNickname ?: "糖原",
                                avatarGuid = notification.actorAvatarGuid,
                                baseUrlProvider = baseUrlProvider,
                                size = 40.dp,
                                onClick = notification.actorUserId?.let { id -> { onOpenUser(id) } },
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = "${notification.actorNickname ?: "系统"} ${notification.actionLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.SemiBold,
                                )
                                Text(
                                    text = notification.createdAt.toFriendlyTime(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!notification.isRead) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
