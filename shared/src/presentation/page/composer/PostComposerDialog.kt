package ink.qingshuige.tangyuan.presentation.page.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.composables.icons.lucide.ImagePlus
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.data.api.CategoryApi
import ink.qingshuige.tangyuan.data.api.ImageApi
import ink.qingshuige.tangyuan.data.api.PostApi
import ink.qingshuige.tangyuan.data.dto.CategoryResponse
import ink.qingshuige.tangyuan.data.dto.CreatePostRequest
import ink.qingshuige.tangyuan.data.dto.PageQuery
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.data.dto.PostSections
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.mimeType
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostComposerDialog(
    canPublishNotice: Boolean,
    initialCategoryId: Long? = null,
    onDismiss: () -> Unit,
    onPublished: (PostResponse) -> Unit,
    categoryApi: CategoryApi = koinInject(),
    imageApi: ImageApi = koinInject(),
    postApi: PostApi = koinInject(),
    baseUrlProvider: ApiBaseUrlProvider = koinInject(),
) {
    val scope = rememberCoroutineScope()
    var categories by remember { mutableStateOf<List<CategoryResponse>>(emptyList()) }
    var isLoadingCategories by remember { mutableStateOf(true) }
    var selectedCategoryId by remember { mutableStateOf(initialCategoryId) }
    var publishAsNotice by remember { mutableStateOf(false) }
    var content by remember { mutableStateOf("") }
    var uploadedImageGuids by remember { mutableStateOf<List<String>>(emptyList()) }
    var isUploadingImage by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        isLoadingCategories = true
        categoryApi.list(PageQuery(page = 1, pageSize = 100)).fold(
            onSuccess = { resp ->
                categories = resp.items
                if (selectedCategoryId == null || resp.items.none { it.id == selectedCategoryId }) {
                    selectedCategoryId = resp.items.firstOrNull()?.id
                }
            },
            onFailure = { error ->
                errorMessage = "加载领域列表失败：${error.userMessage}"
            },
        )
        isLoadingCategories = false
    }

    val imagePicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        onError = { err ->
            errorMessage = "无法打开图片选择器：${err.message ?: "未知错误"}"
        },
    ) { file ->
        if (file == null) return@rememberFilePickerLauncher
        if (uploadedImageGuids.size >= 3) {
            errorMessage = "每条帖子最多附带 3 张图片"
            return@rememberFilePickerLauncher
        }
        scope.launch {
            isUploadingImage = true
            errorMessage = null
            val bytes = runCatching { file.readBytes() }.getOrElse {
                isUploadingImage = false
                errorMessage = "读取图片失败：${it.message ?: "未知错误"}"
                return@launch
            }
            val mime = runCatching { file.mimeType()?.toString() }.getOrNull()
            imageApi.upload(
                fileName = file.name,
                fileBytes = bytes,
                contentType = mime,
            ).fold(
                onSuccess = { meta ->
                    if (meta.guid !in uploadedImageGuids) {
                        uploadedImageGuids = (uploadedImageGuids + meta.guid).take(3)
                    }
                },
                onFailure = { err ->
                    errorMessage = err.userMessage
                },
            )
            isUploadingImage = false
        }
    }

    fun submit() {
        val categoryId = selectedCategoryId
        if (categoryId == null) {
            errorMessage = "请先选择一个领域"
            return
        }
        val trimmedContent = content.trim()
        if (trimmedContent.isEmpty()) {
            errorMessage = "帖子正文不能为空"
            return
        }
        scope.launch {
            isSubmitting = true
            errorMessage = null
            postApi.create(
                CreatePostRequest(
                    categoryId = categoryId,
                    sectionId = if (canPublishNotice && publishAsNotice) PostSections.NOTICE else PostSections.NORMAL,
                    content = trimmedContent,
                    imageGuids = uploadedImageGuids.takeIf { it.isNotEmpty() },
                )
            ).fold(
                onSuccess = { created ->
                    isSubmitting = false
                    onPublished(created)
                },
                onFailure = { err ->
                    isSubmitting = false
                    errorMessage = err.userMessage
                },
            )
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting && !isUploadingImage) onDismiss() },
        title = { Text("发布新帖") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "选择领域",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (isLoadingCategories) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("正在加载领域...", style = MaterialTheme.typography.bodySmall)
                    }
                } else if (categories.isEmpty()) {
                    Text(
                        text = "暂无可选领域，请联系管理员创建领域后再发帖。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) },
                                enabled = !isSubmitting,
                            )
                        }
                    }
                }

                if (canPublishNotice) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("作为社区公告发布", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "将展示在广场顶部公告栏（仅版主/管理员）",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = publishAsNotice,
                            onCheckedChange = { publishAsNotice = it },
                            enabled = !isSubmitting,
                        )
                    }
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 2000) content = it; errorMessage = null },
                    label = { Text("分享此刻的想法...") },
                    supportingText = { Text("${content.length} / 2000") },
                    minLines = 4,
                    maxLines = 8,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { imagePicker.launch() },
                        enabled = !isSubmitting && !isUploadingImage && uploadedImageGuids.size < 3,
                    ) {
                        if (isUploadingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("上传中...")
                        } else {
                            Icon(Lucide.ImagePlus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("添加图片 (${uploadedImageGuids.size}/3)")
                        }
                    }
                }

                if (uploadedImageGuids.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        uploadedImageGuids.forEach { guid ->
                            Box(modifier = Modifier.size(76.dp)) {
                                AsyncImage(
                                    model = baseUrlProvider.buildImageUrl(guid),
                                    contentDescription = "已上传图片",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f))
                                        .clickable(enabled = !isSubmitting) {
                                            uploadedImageGuids = uploadedImageGuids.filterNot { it == guid }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Lucide.X,
                                        contentDescription = "移除图片",
                                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                errorMessage?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = ::submit,
                enabled = !isSubmitting && !isUploadingImage && categories.isNotEmpty(),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("发布中...")
                } else {
                    Text("发布")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting && !isUploadingImage) {
                Text("取消")
            }
        },
    )
}
