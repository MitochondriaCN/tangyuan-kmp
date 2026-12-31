package ink.qingshuige.tangyuan.presentation.page.post

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.CornerDownRight
import com.composables.icons.lucide.ImagePlus
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageCircle
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.core.pagination.PaginationController
import ink.qingshuige.tangyuan.core.session.SessionState
import ink.qingshuige.tangyuan.core.time.toFriendlyTime
import ink.qingshuige.tangyuan.data.api.CommentApi
import ink.qingshuige.tangyuan.data.api.ImageApi
import ink.qingshuige.tangyuan.data.api.PostApi
import ink.qingshuige.tangyuan.data.dto.CommentResponse
import ink.qingshuige.tangyuan.data.dto.CreateCommentRequest
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.presentation.component.ConfirmDeleteDialog
import ink.qingshuige.tangyuan.presentation.component.InlineErrorBanner
import ink.qingshuige.tangyuan.presentation.component.PaginatedLazyColumn
import ink.qingshuige.tangyuan.presentation.component.PostImageGrid
import ink.qingshuige.tangyuan.presentation.component.UserAvatar
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.mimeType
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailDialog(
    postId: Long,
    initialPost: PostResponse?,
    session: SessionState,
    onDismiss: () -> Unit,
    onRequireAuth: () -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenImage: (String) -> Unit,
    onPostDeleted: (Long) -> Unit,
    postApi: PostApi = koinInject(),
    commentApi: CommentApi = koinInject(),
    imageApi: ImageApi = koinInject(),
    baseUrlProvider: ApiBaseUrlProvider = koinInject(),
) {
    val scope = rememberCoroutineScope()
    var post by remember(postId) { mutableStateOf(initialPost) }
    var isLoadingPost by remember(postId) { mutableStateOf(initialPost == null) }
    var postError by remember(postId) { mutableStateOf<String?>(null) }

    val commentPager = remember(postId) {
        PaginationController<CommentResponse>(
            scope = scope,
            pageSize = 20,
            getKey = { it.id },
            fetchPage = { query -> commentApi.listByPost(postId, topLevelOnly = true, query = query) },
        )
    }
    val commentsState by commentPager.state.collectAsState()

    val repliesMap = remember(postId) { mutableStateMapOf<Long, List<CommentResponse>>() }
    val loadingReplies = remember(postId) { mutableStateMapOf<Long, Boolean>() }

    var replyTarget by remember(postId) { mutableStateOf<CommentResponse?>(null) }
    var draftComment by remember(postId) { mutableStateOf("") }
    var commentImageGuid by remember(postId) { mutableStateOf<String?>(null) }
    var isUploadingImage by remember { mutableStateOf(false) }
    var isSendingComment by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }

    var showDeletePostConfirm by remember { mutableStateOf(false) }
    var isDeletingPost by remember { mutableStateOf(false) }
    var deletingComment by remember { mutableStateOf<CommentResponse?>(null) }
    var isDeletingComment by remember { mutableStateOf(false) }

    fun loadPost() {
        scope.launch {
            isLoadingPost = true
            postError = null
            postApi.getById(postId).fold(
                onSuccess = { post = it },
                onFailure = { postError = it.userMessage },
            )
            isLoadingPost = false
        }
    }

    fun loadReplies(parentId: Long) {
        scope.launch {
            loadingReplies[parentId] = true
            commentApi.listReplies(parentId).fold(
                onSuccess = { resp -> repliesMap[parentId] = resp.items },
                onFailure = { actionError = it.userMessage },
            )
            loadingReplies[parentId] = false
        }
    }

    LaunchedEffect(postId) {
        if (initialPost == null) {
            loadPost()
        }
        commentPager.refresh()
    }

    val imagePicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        onError = { err -> actionError = "无法选择图片：${err.message ?: "未知错误"}" },
    ) { file ->
        if (file == null) return@rememberFilePickerLauncher
        scope.launch {
            isUploadingImage = true
            actionError = null
            val bytes = runCatching { file.readBytes() }.getOrElse {
                isUploadingImage = false
                actionError = "读取图片失败"
                return@launch
            }
            val mime = runCatching { file.mimeType()?.toString() }.getOrNull()
            imageApi.upload(file.name, bytes, mime).fold(
                onSuccess = { commentImageGuid = it.guid },
                onFailure = { actionError = it.userMessage },
            )
            isUploadingImage = false
        }
    }

    fun submitComment() {
        if (!session.isAuthenticated) {
            onRequireAuth()
            return
        }
        val text = draftComment.trim()
        if (text.isEmpty()) {
            actionError = "评论内容不能为空"
            return
        }
        val parent = replyTarget
        scope.launch {
            isSendingComment = true
            actionError = null
            commentApi.create(
                CreateCommentRequest(
                    postId = postId,
                    parentCommentId = parent?.id,
                    content = text,
                    imageGuid = commentImageGuid,
                )
            ).fold(
                onSuccess = { created ->
                    draftComment = ""
                    commentImageGuid = null
                    replyTarget = null
                    if (parent == null) {
                        commentPager.prependItem(created)
                    } else {
                        val existing = repliesMap[parent.id].orEmpty()
                        repliesMap[parent.id] = existing + created
                    }
                },
                onFailure = { actionError = it.userMessage },
            )
            isSendingComment = false
        }
    }

    val currentPost = post
    val canDeletePost = currentPost != null && session.isAuthenticated &&
        (session.profile?.id == currentPost.authorId || session.canModerate)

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
                    .widthIn(max = 860.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 2.dp,
            ) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("帖子详情") },
                            navigationIcon = {
                                IconButton(onClick = onDismiss) {
                                    Icon(Lucide.ArrowLeft, contentDescription = "返回")
                                }
                            },
                            actions = {
                                IconButton(onClick = {
                                    loadPost()
                                    commentPager.refresh()
                                }) {
                                    Icon(Lucide.RefreshCw, contentDescription = "刷新")
                                }
                                if (canDeletePost) {
                                    IconButton(onClick = { showDeletePostConfirm = true }) {
                                        Icon(
                                            imageVector = Lucide.Trash2,
                                            contentDescription = "删除帖子",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            },
                        )
                    },
                    bottomBar = {
                        Surface(
                            tonalElevation = 3.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                actionError?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }

                                replyTarget?.let { target ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "正在回复 ${target.authorNickname}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        TextButton(onClick = { replyTarget = null }) {
                                            Text("取消回复")
                                        }
                                    }
                                }

                                commentImageGuid?.let { guid ->
                                    Box(modifier = Modifier.size(56.dp)) {
                                        AsyncImage(
                                            model = baseUrlProvider.buildImageUrl(guid),
                                            contentDescription = "评论附图",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.7f))
                                                .clickable { commentImageGuid = null },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Lucide.X,
                                                contentDescription = "移除图片",
                                                tint = MaterialTheme.colorScheme.inverseOnSurface,
                                                modifier = Modifier.size(11.dp),
                                            )
                                        }
                                    }
                                }

                                if (!session.isAuthenticated) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "登录后即可发表评论与互动",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        FilledTonalButton(onClick = onRequireAuth) {
                                            Text("登录 / 注册")
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        IconButton(
                                            onClick = { imagePicker.launch() },
                                            enabled = !isUploadingImage && !isSendingComment,
                                        ) {
                                            if (isUploadingImage) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(Lucide.ImagePlus, contentDescription = "添加评论图片")
                                            }
                                        }
                                        OutlinedTextField(
                                            value = draftComment,
                                            onValueChange = { if (it.length <= 1000) draftComment = it; actionError = null },
                                            placeholder = {
                                                Text(
                                                    if (replyTarget != null) "回复 ${replyTarget?.authorNickname}..."
                                                    else "写下你的评论..."
                                                )
                                            },
                                            maxLines = 3,
                                            enabled = !isSendingComment,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = ::submitComment,
                                            enabled = !isSendingComment && !isUploadingImage && draftComment.isNotBlank(),
                                        ) {
                                            if (isSendingComment) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(
                                                    Lucide.Send,
                                                    contentDescription = "发送评论",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    PaginatedLazyColumn(
                        pagedState = commentsState,
                        itemKey = { it.id },
                        onLoadMore = { commentPager.loadNextPage() },
                        onRetry = { commentPager.retry() },
                        modifier = Modifier.padding(innerPadding),
                        contentPadding = PaddingValues(16.dp),
                        headerContent = {
                            item(key = "__post_header__") {
                                when {
                                    isLoadingPost && currentPost == null -> {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator()
                                        }
                                    }

                                    postError != null && currentPost == null -> {
                                        InlineErrorBanner(message = postError ?: "加载失败", onRetry = ::loadPost)
                                    }

                                    currentPost != null -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                UserAvatar(
                                                    nickname = currentPost.authorNickname,
                                                    avatarGuid = currentPost.authorAvatarGuid,
                                                    baseUrlProvider = baseUrlProvider,
                                                    size = 44.dp,
                                                    onClick = { onOpenUser(currentPost.authorId) },
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = currentPost.authorNickname,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clickable { onOpenUser(currentPost.authorId) },
                                                    )
                                                    Text(
                                                        text = "${currentPost.createdAt.toFriendlyTime()} · # ${currentPost.categoryName}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }

                                            Text(
                                                text = currentPost.content,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )

                                            if (currentPost.imageGuids.isNotEmpty()) {
                                                PostImageGrid(
                                                    imageGuids = currentPost.imageGuids,
                                                    baseUrlProvider = baseUrlProvider,
                                                    onImageClick = onOpenImage,
                                                )
                                            }

                                            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    Lucide.MessageCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    text = "评论（${commentsState.totalCount}）",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        emptyContent = {
                            Text(
                                text = "还没有评论，来发表第一条讨论吧",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    ) { comment ->
                        val canDelete = session.isAuthenticated &&
                            (session.profile?.id == comment.authorId || session.canModerate)
                        val loadedReplies = repliesMap[comment.id]
                        val isRepliesLoading = loadingReplies[comment.id] == true

                        CommentCard(
                            comment = comment,
                            baseUrlProvider = baseUrlProvider,
                            canDelete = canDelete,
                            replies = loadedReplies,
                            isRepliesLoading = isRepliesLoading,
                            onAuthorClick = onOpenUser,
                            onReplyClick = { replyTarget = comment },
                            onLoadReplies = { loadReplies(comment.id) },
                            onDeleteClick = { deletingComment = comment },
                            onDeleteReplyClick = { deletingComment = it },
                            canDeleteReply = { reply ->
                                session.isAuthenticated &&
                                    (session.profile?.id == reply.authorId || session.canModerate)
                            },
                            onImageClick = onOpenImage,
                        )
                    }
                }
            }
        }
    }

    if (showDeletePostConfirm && currentPost != null) {
        ConfirmDeleteDialog(
            title = "删除帖子",
            message = "确定要删除这条帖子吗？删除后将无法恢复。",
            isDeleting = isDeletingPost,
            onConfirm = {
                scope.launch {
                    isDeletingPost = true
                    val isOwner = session.profile?.id == currentPost.authorId
                    val res = if (isOwner) postApi.delete(currentPost.id) else postApi.deleteAny(currentPost.id)
                    isDeletingPost = false
                    res.fold(
                        onSuccess = {
                            showDeletePostConfirm = false
                            onPostDeleted(currentPost.id)
                        },
                        onFailure = {
                            showDeletePostConfirm = false
                            actionError = it.userMessage
                        },
                    )
                }
            },
            onDismiss = { showDeletePostConfirm = false },
        )
    }

    deletingComment?.let { target ->
        ConfirmDeleteDialog(
            title = "删除评论",
            message = "确定要删除这条评论（及其子回复）吗？",
            isDeleting = isDeletingComment,
            onConfirm = {
                scope.launch {
                    isDeletingComment = true
                    val isOwner = session.profile?.id == target.authorId
                    val res = if (isOwner) commentApi.delete(target.id) else commentApi.deleteAny(target.id)
                    isDeletingComment = false
                    res.fold(
                        onSuccess = {
                            if (target.parentCommentId == null) {
                                commentPager.removeItems { it.id == target.id }
                                repliesMap.remove(target.id)
                            } else {
                                val pid = target.parentCommentId
                                repliesMap[pid] = repliesMap[pid].orEmpty().filterNot { it.id == target.id }
                            }
                            deletingComment = null
                        },
                        onFailure = {
                            deletingComment = null
                            actionError = it.userMessage
                        },
                    )
                }
            },
            onDismiss = { deletingComment = null },
        )
    }
}

@Composable
private fun CommentCard(
    comment: CommentResponse,
    baseUrlProvider: ApiBaseUrlProvider,
    canDelete: Boolean,
    replies: List<CommentResponse>?,
    isRepliesLoading: Boolean,
    onAuthorClick: (Long) -> Unit,
    onReplyClick: () -> Unit,
    onLoadReplies: () -> Unit,
    onDeleteClick: () -> Unit,
    onDeleteReplyClick: (CommentResponse) -> Unit,
    canDeleteReply: (CommentResponse) -> Boolean,
    onImageClick: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                UserAvatar(
                    nickname = comment.authorNickname,
                    avatarGuid = comment.authorAvatarGuid,
                    baseUrlProvider = baseUrlProvider,
                    size = 32.dp,
                    onClick = { onAuthorClick(comment.authorId) },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = comment.authorNickname,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { onAuthorClick(comment.authorId) },
                    )
                    Text(
                        text = comment.createdAt.toFriendlyTime(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onReplyClick) {
                    Text("回复")
                }
                if (canDelete) {
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Lucide.Trash2,
                            contentDescription = "删除评论",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Text(
                text = comment.content,
                style = MaterialTheme.typography.bodyMedium,
            )

            comment.imageGuid?.let { guid ->
                AsyncImage(
                    model = baseUrlProvider.buildImageUrl(guid),
                    contentDescription = "评论图片",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 160.dp, height = 110.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable { onImageClick(guid) },
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onLoadReplies,
                    enabled = !isRepliesLoading,
                ) {
                    Icon(Lucide.CornerDownRight, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        when {
                            isRepliesLoading -> "加载回复中..."
                            replies == null -> "查看子回复"
                            replies.isEmpty() -> "暂无子回复（刷新）"
                            else -> "已展开 ${replies.size} 条回复（刷新）"
                        }
                    )
                }
            }

            if (!replies.isNullOrEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    replies.forEach { reply ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    UserAvatar(
                                        nickname = reply.authorNickname,
                                        avatarGuid = reply.authorAvatarGuid,
                                        baseUrlProvider = baseUrlProvider,
                                        size = 24.dp,
                                        onClick = { onAuthorClick(reply.authorId) },
                                    )
                                    Text(
                                        text = reply.authorNickname,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onAuthorClick(reply.authorId) },
                                    )
                                    Text(
                                        text = reply.createdAt.toFriendlyTime(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (canDeleteReply(reply)) {
                                        IconButton(
                                            onClick = { onDeleteReplyClick(reply) },
                                            modifier = Modifier.size(24.dp),
                                        ) {
                                            Icon(
                                                Lucide.Trash2,
                                                contentDescription = "删除回复",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                                Text(text = reply.content, style = MaterialTheme.typography.bodySmall)
                                reply.imageGuid?.let { guid ->
                                    Spacer(modifier = Modifier.height(4.dp))
                                    AsyncImage(
                                        model = baseUrlProvider.buildImageUrl(guid),
                                        contentDescription = "回复图片",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 120.dp, height = 84.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onImageClick(guid) },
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
