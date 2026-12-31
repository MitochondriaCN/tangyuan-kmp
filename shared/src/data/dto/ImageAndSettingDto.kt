package ink.qingshuige.tangyuan.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class ImageMetadataResponse(
    val id: Long,
    val guid: String,
    val extension: String,
    val contentType: String,
    val sizeBytes: Long,
    val sha256Hash: String,
    val uploaderUserId: Long,
    val uploaderNickname: String,
    val createdAt: String,
)

@Serializable
data class ImageDownloadUrlResponse(
    val url: String,
    val expiresAt: String? = null,
    val contentType: String,
)

@Serializable
data class SettingResponse(
    val key: String,
    val value: JsonElement,
)

@Serializable
data class UpdateSettingRequest(
    val value: JsonElement,
)

@Serializable
data class ImageUploadSettingsDto(
    val maxFileSizeBytes: Long = 5L * 1024L * 1024L,
    val maxUploadsPerDay: Int = 50,
)
