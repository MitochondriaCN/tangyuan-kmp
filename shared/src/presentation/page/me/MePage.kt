package ink.qingshuige.tangyuan.presentation.page.me

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.ImagePlus
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Server
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.User
import ink.qingshuige.tangyuan.Platform
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.core.session.SessionState
import ink.qingshuige.tangyuan.core.session.SessionStore
import ink.qingshuige.tangyuan.core.time.toFriendlyTime
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.data.dto.UpdateProfileRequest
import ink.qingshuige.tangyuan.data.dto.UserProfileDto
import ink.qingshuige.tangyuan.presentation.component.ConfirmDeleteDialog
import ink.qingshuige.tangyuan.presentation.component.EmptyStateCard
import ink.qingshuige.tangyuan.presentation.component.InlineErrorBanner
import ink.qingshuige.tangyuan.presentation.component.PaginatedLazyColumn
import ink.qingshuige.tangyuan.presentation.component.PostCard
import ink.qingshuige.tangyuan.presentation.component.RoleBadge
import ink.qingshuige.tangyuan.presentation.component.UserAvatar
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.mimeType
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MePage(
    viewModel: MeViewModel,
    session: SessionState,
    onRequireAuth: (Boolean) -> Unit,
    onOpenPost: (PostResponse) -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenImage: (String) -> Unit,
    sessionStore: SessionStore = koinInject(),
    baseUrlProvider: ApiBaseUrlProvider = koinInject(),
    platform: Platform = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentBaseUrl by baseUrlProvider.baseUrl.collectAsStateWithLifecycle()

    var showEditProfile by remember { mutableStateOf(false) }
    var showChangeEmail by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showAdminSettings by remember { mutableStateOf(false) }
    var showServerConfig by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }

    LaunchedEffect(session.profile?.id) {
        viewModel.bindUser(session.profile?.id)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("我的", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showServerConfig = true }) {
                        Icon(Lucide.Server, contentDescription = "服务端设置")
                    }
                    if (session.isAuthenticated) {
                        IconButton(onClick = {
                            sessionStore.refreshSession()
                            viewModel.refreshUserDetails()
                        }) {
                            Icon(Lucide.RefreshCw, contentDescription = "刷新资料")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (!session.isAuthenticated) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Lucide.User,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "欢迎来到糖原社区",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "游客可直接浏览帖子、领域与搜索；登录后即可发帖、评论、关注好友并接收实时通知。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(onClick = { onRequireAuth(false) }) {
                                    Icon(Lucide.LogIn, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("登录")
                                }
                                FilledTonalButton(onClick = { onRequireAuth(true) }) {
                                    Text("注册新账号")
                                }
                            }
                        }
                    }

                    ServerStatusCard(
                        currentBaseUrl = currentBaseUrl,
                        health = state.health,
                        platform = platform,
                        onCheckHealth = viewModel::checkHealth,
                        onConfigure = { showServerConfig = true },
                    )
                }
            } else {
                val profile = session.profile
                PaginatedLazyColumn(
                    pagedState = state.myPosts,
                    itemKey = { it.id },
                    onLoadMore = viewModel::loadMorePosts,
                    onRetry = viewModel::retryPosts,
                    modifier = Modifier.widthIn(max = 860.dp),
                    contentPadding = PaddingValues(16.dp),
                    headerContent = {
                        item(key = "__me_header__") {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                state.actionMessage?.let { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        )
                                    }
                                }
                                (session.errorMessage ?: state.actionError)?.let { err ->
                                    InlineErrorBanner(message = err, onRetry = { sessionStore.refreshSession() })
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        if (profile == null) {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                CircularProgressIndicator()
                                            }
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            ) {
                                                UserAvatar(
                                                    nickname = profile.nickname,
                                                    avatarGuid = profile.avatarGuid,
                                                    baseUrlProvider = baseUrlProvider,
                                                    size = 64.dp,
                                                    onClick = { onOpenUser(profile.id) },
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Text(
                                                            text = profile.nickname,
                                                            style = MaterialTheme.typography.titleLarge,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                        RoleBadge(role = profile.role)
                                                    }
                                                    Text(
                                                        text = profile.email,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append("加入于 ${profile.createdAt.toFriendlyTime()}")
                                                            profile.isoRegionName?.takeIf { it.isNotBlank() }?.let {
                                                                append(" · $it")
                                                            }
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }

                                            profile.bio?.takeIf { it.isNotBlank() }?.let { bio ->
                                                Text(text = bio, style = MaterialTheme.typography.bodyMedium)
                                            }

                                            state.followStats?.let { stats ->
                                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                                    TextButton(onClick = { onOpenUser(profile.id) }) {
                                                        Text("关注 ${stats.followingCount} · 粉丝 ${stats.followerCount}")
                                                    }
                                                }
                                            }

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                FilledTonalButton(onClick = {
                                                    viewModel.clearFeedback()
                                                    showEditProfile = true
                                                }) {
                                                    Icon(Lucide.Pencil, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("编辑资料")
                                                }
                                                OutlinedButton(onClick = {
                                                    viewModel.clearFeedback()
                                                    showChangeEmail = true
                                                }) {
                                                    Text(
                                                        if (profile.email.endsWith("@tangyuan.legacy")) "绑定邮箱" else "更换邮箱",
                                                    )
                                                }
                                                OutlinedButton(onClick = {
                                                    viewModel.clearFeedback()
                                                    showChangePassword = true
                                                }) {
                                                    Icon(Lucide.KeyRound, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("修改密码")
                                                }
                                                if (session.isAdmin) {
                                                    OutlinedButton(onClick = {
                                                        viewModel.clearFeedback()
                                                        viewModel.loadImageUploadSettings()
                                                        showAdminSettings = true
                                                    }) {
                                                        Icon(Lucide.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("系统配置")
                                                    }
                                                }
                                                OutlinedButton(onClick = { sessionStore.logout() }) {
                                                    Icon(Lucide.LogOut, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("退出登录")
                                                }
                                                TextButton(
                                                    onClick = {
                                                        viewModel.clearFeedback()
                                                        showDeleteAccount = true
                                                    },
                                                    colors = ButtonDefaults.textButtonColors(
                                                        contentColor = MaterialTheme.colorScheme.error,
                                                    ),
                                                ) {
                                                    Icon(Lucide.Trash2, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("注销账号")
                                                }
                                            }
                                        }
                                    }
                                }

                                ServerStatusCard(
                                    currentBaseUrl = currentBaseUrl,
                                    health = state.health,
                                    platform = platform,
                                    onCheckHealth = viewModel::checkHealth,
                                    onConfigure = { showServerConfig = true },
                                )

                                HorizontalDivider()
                                Text(
                                    text = "我的帖子（${state.myPosts.totalCount}）",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    },
                    emptyContent = {
                        EmptyStateCard(
                            icon = Lucide.User,
                            title = "你还没有发布过帖子",
                            subtitle = "去广场或任意领域分享你的第一条动态吧。",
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
    }

    if (showEditProfile && session.profile != null) {
        EditProfileDialog(
            profile = session.profile,
            baseUrlProvider = baseUrlProvider,
            isSubmitting = state.isSubmittingAction,
            errorMessage = state.actionError,
            onUploadAvatar = viewModel::uploadAvatar,
            onDismiss = { showEditProfile = false },
            onSave = { req -> viewModel.updateProfile(req) { showEditProfile = false } },
        )
    }

    if (showChangeEmail) {
        ChangeEmailDialog(
            isLegacyPlaceholder = session.profile?.email?.endsWith("@tangyuan.legacy") == true,
            isSubmitting = state.isSubmittingAction,
            errorMessage = state.actionError,
            onDismiss = { showChangeEmail = false },
            onSubmit = { email, currentPassword ->
                viewModel.changeEmail(email, currentPassword) { showChangeEmail = false }
            },
        )
    }

    if (showChangePassword) {
        ChangePasswordDialog(
            isSubmitting = state.isSubmittingAction,
            errorMessage = state.actionError,
            onDismiss = { showChangePassword = false },
            onSubmit = { current, next ->
                viewModel.changePassword(current, next) { showChangePassword = false }
            },
        )
    }

    if (showAdminSettings) {
        AdminImageSettingsDialog(
            isLoading = state.isLoadingSettings,
            isSubmitting = state.isSubmittingAction,
            initialMaxFileSizeBytes = state.imageUploadSettings?.maxFileSizeBytes ?: (5L * 1024L * 1024L),
            initialMaxUploadsPerDay = state.imageUploadSettings?.maxUploadsPerDay ?: 50,
            errorMessage = state.actionError,
            onDismiss = { showAdminSettings = false },
            onSave = { maxSize, maxPerDay ->
                viewModel.saveImageUploadSettings(maxSize, maxPerDay) { showAdminSettings = false }
            },
        )
    }

    if (showServerConfig) {
        ServerConfigDialog(
            currentUrl = currentBaseUrl,
            defaultUrl = baseUrlProvider.currentDefaultUrl,
            onDismiss = { showServerConfig = false },
            onSave = { newUrl ->
                val ok = viewModel.updateApiBaseUrl(newUrl)
                if (ok) showServerConfig = false
                ok
            },
            onReset = {
                viewModel.resetApiBaseUrl()
                showServerConfig = false
            },
        )
    }

    if (showDeleteAccount) {
        ConfirmDeleteDialog(
            title = "注销当前账号",
            message = "注销后你的账号及相关数据将被永久删除且无法恢复，确定继续吗？",
            confirmLabel = "确认注销",
            isDeleting = state.isSubmittingAction,
            errorMessage = state.actionError,
            onConfirm = { viewModel.deleteAccount { showDeleteAccount = false } },
            onDismiss = { showDeleteAccount = false },
        )
    }
}

@Composable
private fun ServerStatusCard(
    currentBaseUrl: String,
    health: HealthStatusUi,
    platform: Platform,
    onCheckHealth: () -> Unit,
    onConfigure: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Lucide.Activity, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "后端服务连接",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onCheckHealth, enabled = !health.isChecking) {
                    Text(if (health.isChecking) "检测中..." else "测速")
                }
                TextButton(onClick = onConfigure) {
                    Text("切换地址")
                }
            }

            Text(
                text = "API 地址：$currentBaseUrl",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val statusText = when {
                health.isChecking -> "正在检查 /health/check ..."
                health.isReachable == true -> "服务在线 · 延迟 ${health.latencyMillis ?: 0} ms · 服务器时间 ${health.serverTime.orEmpty()}"
                health.isReachable == false -> "连接失败：${health.errorMessage ?: "无法访问后端"}"
                else -> "尚未检测"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (health.isReachable == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
            )
            Text(
                text = "运行环境：${platform.name} · v${platform.buildName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfileDto,
    baseUrlProvider: ApiBaseUrlProvider,
    isSubmitting: Boolean,
    errorMessage: String?,
    onUploadAvatar: suspend (String, ByteArray, String?) -> Result<String>,
    onDismiss: () -> Unit,
    onSave: (UpdateProfileRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var nickname by remember { mutableStateOf(profile.nickname) }
    var avatarGuid by remember { mutableStateOf(profile.avatarGuid) }
    var phoneNumber by remember { mutableStateOf(profile.phoneNumber.orEmpty()) }
    var isoRegionName by remember { mutableStateOf(profile.isoRegionName.orEmpty()) }
    var bio by remember { mutableStateOf(profile.bio.orEmpty()) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        onError = { err -> localError = "无法选择头像：${err.message ?: "未知错误"}" },
    ) { file ->
        if (file == null) return@rememberFilePickerLauncher
        scope.launch {
            isUploadingAvatar = true
            localError = null
            val bytes = runCatching { file.readBytes() }.getOrElse {
                isUploadingAvatar = false
                localError = "读取图片失败"
                return@launch
            }
            val mime = runCatching { file.mimeType()?.toString() }.getOrNull()
            onUploadAvatar(file.name, bytes, mime).fold(
                onSuccess = { avatarGuid = it },
                onFailure = { localError = it.userMessage },
            )
            isUploadingAvatar = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting && !isUploadingAvatar) onDismiss() },
        title = { Text("编辑个人资料") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    UserAvatar(
                        nickname = nickname.ifBlank { profile.nickname },
                        avatarGuid = avatarGuid,
                        baseUrlProvider = baseUrlProvider,
                        size = 54.dp,
                    )
                    OutlinedButton(
                        onClick = { avatarPicker.launch() },
                        enabled = !isSubmitting && !isUploadingAvatar,
                    ) {
                        if (isUploadingAvatar) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("上传中...")
                        } else {
                            Icon(Lucide.ImagePlus, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("更换头像")
                        }
                    }
                    if (!avatarGuid.isNullOrBlank()) {
                        TextButton(onClick = { avatarGuid = null }, enabled = !isSubmitting) {
                            Text("清除")
                        }
                    }
                }

                OutlinedTextField(
                    value = nickname,
                    onValueChange = { if (it.length <= 20) nickname = it; localError = null },
                    label = { Text("昵称（1-20 字）") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 300) bio = it },
                    label = { Text("个人简介（最多 300 字）") },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = isoRegionName,
                        onValueChange = { if (it.length <= 8) isoRegionName = it },
                        label = { Text("地区代码") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { if (it.length <= 32) phoneNumber = it },
                        label = { Text("手机号") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1.3f),
                    )
                }

                (localError ?: errorMessage)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nickname.trim().isEmpty()) {
                        localError = "昵称不能为空"
                    } else {
                        onSave(
                            UpdateProfileRequest(
                                nickname = nickname.trim(),
                                avatarGuid = avatarGuid,
                                phoneNumber = phoneNumber.trim().takeIf { it.isNotEmpty() },
                                isoRegionName = isoRegionName.trim().uppercase().takeIf { it.isNotEmpty() },
                                bio = bio.trim().takeIf { it.isNotEmpty() },
                            )
                        )
                    }
                },
                enabled = !isSubmitting && !isUploadingAvatar,
            ) {
                Text(if (isSubmitting) "保存中..." else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting && !isUploadingAvatar) {
                Text("取消")
            }
        },
    )
}

@Composable
private fun ChangeEmailDialog(
    isLegacyPlaceholder: Boolean,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(if (isLegacyPlaceholder) "绑定真实邮箱" else "更换邮箱") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isLegacyPlaceholder) {
                    Text(
                        text = "你当前使用的是老账号占位邮箱。绑定真实邮箱后，今后请使用邮箱和密码登录。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; localError = null },
                    label = { Text("新邮箱") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; localError = null },
                    label = { Text("当前密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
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
                    val cleanEmail = email.trim()
                    when {
                        cleanEmail.isEmpty() || !cleanEmail.contains('@') -> localError = "请输入有效的邮箱地址"
                        currentPassword.isEmpty() -> localError = "请输入当前密码"
                        else -> onSubmit(cleanEmail, currentPassword)
                    }
                },
                enabled = !isSubmitting,
            ) {
                Text(if (isSubmitting) "提交中..." else "确认")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("取消")
            }
        },
    )
}

@Composable
private fun ChangePasswordDialog(
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("修改密码") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; localError = null },
                    label = { Text("当前密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = { Text("新密码（至少 8 位）") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = { Text("确认新密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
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
                    when {
                        currentPassword.isEmpty() -> localError = "请输入当前密码"
                        newPassword.length < 8 -> localError = "新密码长度至少为 8 位"
                        newPassword != confirmPassword -> localError = "两次输入的新密码不一致"
                        else -> onSubmit(currentPassword, newPassword)
                    }
                },
                enabled = !isSubmitting,
            ) {
                Text(if (isSubmitting) "提交中..." else "确认修改")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("取消")
            }
        },
    )
}

@Composable
private fun AdminImageSettingsDialog(
    isLoading: Boolean,
    isSubmitting: Boolean,
    initialMaxFileSizeBytes: Long,
    initialMaxUploadsPerDay: Int,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (Long, Int) -> Unit,
) {
    var maxFileSizeMb by remember(initialMaxFileSizeBytes) {
        mutableStateOf((initialMaxFileSizeBytes / (1024L * 1024L)).coerceAtLeast(1L).toString())
    }
    var maxPerDay by remember(initialMaxUploadsPerDay) {
        mutableStateOf(initialMaxUploadsPerDay.toString())
    }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("系统配置 · ImageUpload") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("正在读取当前配置...")
                    }
                } else {
                    OutlinedTextField(
                        value = maxFileSizeMb,
                        onValueChange = { maxFileSizeMb = it.filter(Char::isDigit); localError = null },
                        label = { Text("单张图片大小上限（MB）") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = maxPerDay,
                        onValueChange = { maxPerDay = it.filter(Char::isDigit); localError = null },
                        label = { Text("单用户每日上传上限（张）") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                (localError ?: errorMessage)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mb = maxFileSizeMb.toLongOrNull()
                    val count = maxPerDay.toIntOrNull()
                    when {
                        mb == null || mb <= 0L -> localError = "请输入有效的 MB 数值"
                        count == null || count <= 0 -> localError = "请输入有效的每日上传数量"
                        else -> onSave(mb * 1024L * 1024L, count)
                    }
                },
                enabled = !isLoading && !isSubmitting,
            ) {
                Text(if (isSubmitting) "保存中..." else "保存配置")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("关闭")
            }
        },
    )
}

@Composable
private fun ServerConfigDialog(
    currentUrl: String,
    defaultUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Boolean,
    onReset: () -> Unit,
) {
    var inputUrl by remember(currentUrl) { mutableStateOf(currentUrl.trimEnd('/')) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("后端 API 地址设置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "支持在运行时切换后端地址（Web 端也可通过部署目录中的 config.js 统一注入默认值）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = inputUrl,
                    onValueChange = { inputUrl = it; errorMessage = null },
                    label = { Text("API Base URL") },
                    placeholder = { Text("例如 https://api.tangyuan.example.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "当前默认：$defaultUrl",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (!onSave(inputUrl)) {
                    errorMessage = "请输入以 http:// 或 https:// 开头的有效地址"
                }
            }) {
                Text("应用并测速")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) {
                    Text("恢复默认")
                }
                TextButton(onClick = onDismiss) {
                    Text("取消")
                }
            }
        },
    )
}
