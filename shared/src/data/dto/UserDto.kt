package ink.qingshuige.tangyuan.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class PublicUserDto(
    val id: Long,
    val nickname: String,
    val avatarGuid: String? = null,
    val isoRegionName: String? = null,
    val bio: String? = null,
    val createdAt: String,
)

@Serializable
data class UpdateProfileRequest(
    val nickname: String,
    val avatarGuid: String? = null,
    val phoneNumber: String? = null,
    val isoRegionName: String? = null,
    val bio: String? = null,
)

@Serializable
data class ChangeEmailRequest(
    val email: String,
    val currentPassword: String,
)

@Serializable
data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String,
)
