package ink.qingshuige.tangyuan.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class HealthCheckResponse(
    val serverTime: String,
)
