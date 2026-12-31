package ink.qingshuige.tangyuan.presentation.page.feed

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Compass
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Megaphone
import com.composables.icons.lucide.PenLine
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Scale
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.presentation.component.EmptyStateCard
import ink.qingshuige.tangyuan.presentation.component.InlineErrorBanner
import ink.qingshuige.tangyuan.presentation.component.PostCard
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedPage(
    viewModel: FeedViewModel,
    onOpenPost: (PostResponse) -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenCategory: (Long) -> Unit,
    onOpenImage: (String) -> Unit,
    onComposePost: () -> Unit,
    baseUrlProvider: ApiBaseUrlProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val isScrolled by remember { derivedStateOf { listState.canScrollBackward } }
    val headerColor by animateColorAsState(
        targetValue = if (isScrolled) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface,
    )

    Scaffold(
        topBar = {
            Surface(color = headerColor) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        title = {
                            Column {
                                Text("糖原广场", fontWeight = FontWeight.Bold)
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.refreshAll() },
                                enabled = !state.isLoading,
                            ) {
                                Icon(Lucide.RefreshCw, contentDescription = "刷新广场")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                        ),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FeedMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.mode == mode,
                                onClick = { viewModel.selectMode(mode) },
                                label = { Text(mode.label) },
                            )
                        }

                        if (state.mode == FeedMode.RECOMMEND) {
                            FilterChip(
                                selected = state.categoryBalanced,
                                onClick = { viewModel.toggleCategoryBalanced() },
                                leadingIcon = {
                                    Icon(
                                        Lucide.Scale,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                },
                                label = { Text("领域均衡") },
                            )
                        }

                        if (state.mode == FeedMode.WEEKLY) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                ) {
                                    IconButton(
                                        onClick = { viewModel.stepWeek(1) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(Lucide.ChevronLeft, contentDescription = "更早一周", modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = when (state.weeksAgo) {
                                            0 -> "本周"
                                            1 -> "上周"
                                            else -> "${state.weeksAgo}周前"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                    )
                                    IconButton(
                                        onClick = { viewModel.stepWeek(-1) },
                                        enabled = state.weeksAgo > 0,
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(Lucide.ChevronRight, contentDescription = "更近一周", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onComposePost,
                icon = { Icon(Lucide.PenLine, contentDescription = null) },
                text = { Text("发帖") },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.latestNotice?.let { notice ->
                    item(key = "__notice_${notice.id}__") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPost(notice) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Lucide.Megaphone,
                                    contentDescription = "公告",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "最新社区公告 · ${notice.authorNickname}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                    Text(
                                        text = notice.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                state.errorMessage?.let { err ->
                    item(key = "__feed_error__") {
                        InlineErrorBanner(message = err, onRetry = { viewModel.refreshFeed() })
                    }
                }

                if (state.isLoading && state.posts.isEmpty()) {
                    item(key = "__feed_initial_loading__") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (!state.isLoading && state.posts.isEmpty() && state.errorMessage == null) {
                    item(key = "__feed_empty__") {
                        EmptyStateCard(
                            icon = Lucide.Compass,
                            title = "这里还空荡荡的",
                            subtitle = if (state.mode == FeedMode.WEEKLY) {
                                "这一周暂时没有新帖子，试着切换时间或发布第一条内容吧。"
                            } else {
                                "暂无推荐内容，点击右下角「发帖」开启第一段讨论。"
                            },
                            action = {
                                FilledTonalButton(onClick = { viewModel.refreshFeed() }) {
                                    Text("重新加载")
                                }
                            },
                        )
                    }
                } else {
                    items(
                        items = state.posts,
                        key = { it.id },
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

                    item(key = "__feed_footer__") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                state.mode == FeedMode.RECOMMEND && state.isAppending -> {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                }

                                state.mode == FeedMode.RECOMMEND && state.hasMoreRecommend -> {
                                    FilledTonalButton(onClick = { viewModel.loadMoreRecommend() }) {
                                        Text("继续循秩推荐")
                                    }
                                }

                                state.mode == FeedMode.RANDOM || state.mode == FeedMode.WEEKLY -> {
                                    TextButton(onClick = { viewModel.refreshFeed() }) {
                                        Icon(Lucide.RefreshCw, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("换一批看看")
                                    }
                                }

                                else -> {
                                    Text(
                                        text = "已探索完当前推荐，点击顶部刷新可重新抽样",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.isLoading && state.posts.isNotEmpty()) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                )
            }
        }
    }
}
