package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.data.dto.ChangeEmailRequest
import ink.qingshuige.tangyuan.data.dto.ChangePasswordRequest
import ink.qingshuige.tangyuan.data.dto.PublicUserDto
import ink.qingshuige.tangyuan.data.dto.UpdateProfileRequest
import ink.qingshuige.tangyuan.data.dto.UserProfileDto

class UserApi(private val api: ApiClient) {
    suspend fun getPublicUser(id: Long): Result<PublicUserDto> =
        api.get("user/$id")

    suspend fun getMe(): Result<UserProfileDto> =
        api.get("user/me")

    suspend fun updateMe(request: UpdateProfileRequest): Result<UserProfileDto> =
        api.put("user/me", body = request)

    suspend fun changeEmail(request: ChangeEmailRequest): Result<UserProfileDto> =
        api.put("user/me/email", body = request)

    suspend fun changePassword(request: ChangePasswordRequest): Result<Unit> =
        api.put("user/me/password", body = request)

    suspend fun deleteMe(): Result<Unit> =
        api.delete("user/me")

    suspend fun deleteAny(id: Long): Result<Unit> =
        api.delete("user/any/$id")
}
