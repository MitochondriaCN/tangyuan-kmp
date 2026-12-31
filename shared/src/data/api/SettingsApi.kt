package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.data.dto.ImageUploadSettingsDto
import ink.qingshuige.tangyuan.data.dto.SettingResponse
import ink.qingshuige.tangyuan.data.dto.UpdateSettingRequest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement

class SettingsApi(
    private val api: ApiClient,
    private val json: Json,
) {
    suspend fun getSetting(key: String): Result<SettingResponse> =
        api.get("settings/$key")

    suspend fun updateSetting(key: String, request: UpdateSettingRequest): Result<SettingResponse> =
        api.put("settings/$key", body = request)

    suspend fun getImageUploadSettings(): Result<ImageUploadSettingsDto> =
        getSetting("ImageUpload").mapCatching { response ->
            json.decodeFromJsonElement<ImageUploadSettingsDto>(response.value)
        }

    suspend fun updateImageUploadSettings(settings: ImageUploadSettingsDto): Result<ImageUploadSettingsDto> =
        updateSetting(
            key = "ImageUpload",
            request = UpdateSettingRequest(value = json.encodeToJsonElement(settings)),
        ).mapCatching { response ->
            json.decodeFromJsonElement<ImageUploadSettingsDto>(response.value)
        }
}
