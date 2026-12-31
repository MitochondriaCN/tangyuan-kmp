package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.core.network.SkipAuthAttributeKey
import ink.qingshuige.tangyuan.data.dto.HealthCheckResponse

class HealthApi(private val api: ApiClient) {
    suspend fun check(): Result<HealthCheckResponse> =
        api.get("health/check") {
            attributes.put(SkipAuthAttributeKey, true)
        }
}
