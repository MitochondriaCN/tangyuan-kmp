package ink.qingshuige.tangyuan.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val nickname: String,
    val avatarGuid: String? = null,
    val phoneNumber: String? = null,
    val isoRegionName: String? = null,
)

@Serializable
data class UserProfileDto(
    val id: Long,
    val email: String,
    val nickname: String,
    val role: String,
    val avatarGuid: String? = null,
    val phoneNumber: String? = null,
    val isoRegionName: String? = null,
    val bio: String? = null,
    val createdAt: String,
)

@Serializable
data class LoginResponse(
    val accessToken: String,
    val expiresAt: String,
    val user: UserProfileDto,
)

@Serializable
data class CapabilitiesResponse(
    val capabilities: Map<String, Boolean> = emptyMap(),
)
