package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.core.network.SkipAuthAttributeKey
import ink.qingshuige.tangyuan.data.dto.CapabilitiesResponse
import ink.qingshuige.tangyuan.data.dto.LoginRequest
import ink.qingshuige.tangyuan.data.dto.LoginResponse
import ink.qingshuige.tangyuan.data.dto.RegisterRequest

class AuthApi(private val api: ApiClient) {
    suspend fun login(request: LoginRequest): Result<LoginResponse> =
        api.post("auth/login", body = request) {
            attributes.put(SkipAuthAttributeKey, true)
        }

    suspend fun register(request: RegisterRequest): Result<LoginResponse> =
        api.post("auth/register", body = request) {
            attributes.put(SkipAuthAttributeKey, true)
        }

    suspend fun getCapabilities(): Result<CapabilitiesResponse> =
        api.get("auth/capabilities")
}
