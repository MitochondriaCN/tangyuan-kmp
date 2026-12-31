package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.data.dto.FollowStatsResponse
import ink.qingshuige.tangyuan.data.dto.PageQuery
import ink.qingshuige.tangyuan.data.dto.PagedResponse
import ink.qingshuige.tangyuan.data.dto.PublicUserDto
import ink.qingshuige.tangyuan.data.dto.pageParams

class SocialApi(private val api: ApiClient) {
    suspend fun listFollowing(
        userId: Long,
        query: PageQuery = PageQuery(),
    ): Result<PagedResponse<PublicUserDto>> =
        api.get("social/following/$userId") {
            pageParams(query)
        }

    suspend fun listFollowers(
        userId: Long,
        query: PageQuery = PageQuery(),
    ): Result<PagedResponse<PublicUserDto>> =
        api.get("social/followers/$userId") {
            pageParams(query)
        }

    suspend fun getStats(userId: Long): Result<FollowStatsResponse> =
        api.get("social/stats/$userId")

    suspend fun follow(targetUserId: Long): Result<Unit> =
        api.post("social/follow/$targetUserId")

    suspend fun unfollow(targetUserId: Long): Result<Unit> =
        api.delete("social/follow/$targetUserId")
}
