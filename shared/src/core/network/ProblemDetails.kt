package ink.qingshuige.tangyuan.core.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class ProblemDetails(
    val type: String? = null,
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    val instance: String? = null,
    val errors: Map<String, List<String>>? = null,
    val existingImage: JsonElement? = null,
) {
    val firstValidationError: String?
        get() = errors?.values?.firstOrNull()?.firstOrNull()

    val displayMessage: String?
        get() = firstValidationError ?: detail ?: title
}
