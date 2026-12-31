package ink.qingshuige.tangyuan.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class FollowStatsResponse(
    val userId: Long,
    val followingCount: Long,
    val followerCount: Long,
    val isFollowing: Boolean,
)
