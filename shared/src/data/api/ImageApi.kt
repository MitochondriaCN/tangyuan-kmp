package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.core.network.ApiException
import ink.qingshuige.tangyuan.data.dto.ImageDownloadUrlResponse
import ink.qingshuige.tangyuan.data.dto.ImageMetadataResponse
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement

class ImageApi(
    private val api: ApiClient,
    private val json: Json,
) {
    suspend fun upload(
        fileName: String,
        fileBytes: ByteArray,
        contentType: String? = null,
    ): Result<ImageMetadataResponse> {
        val result = api.postMultipart<ImageMetadataResponse>(path = "image/upload") {
            val escapedFileName = fileName.replace("\"", "\\\"")
            append(
                key = "file",
                value = fileBytes,
                headers = Headers.build {
                    append(
                        HttpHeaders.ContentDisposition,
                        "form-data; name=\"file\"; filename=\"$escapedFileName\"",
                    )
                    contentType?.let { append(HttpHeaders.ContentType, it) }
                },
            )
        }
        val exception = result.exceptionOrNull() as? ApiException
        if (exception?.statusCode == 409) {
            val existingElement = exception.problem?.existingImage
            if (existingElement != null) {
                val reused = runCatching {
                    json.decodeFromJsonElement<ImageMetadataResponse>(existingElement)
                }.getOrNull()
                if (reused != null) {
                    return Result.success(reused)
                }
            }
        }
        return result
    }

    suspend fun getMetadata(guid: String): Result<ImageMetadataResponse> =
        api.get("image/$guid/metadata")

    suspend fun getAccessUrl(guid: String): Result<ImageDownloadUrlResponse> =
        api.get("image/$guid/url")

    suspend fun delete(guid: String): Result<Unit> =
        api.delete("image/$guid")

    suspend fun deleteAny(guid: String): Result<Unit> =
        api.delete("image/any/$guid")
}
