package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.data.dto.NotificationResponse
import ink.qingshuige.tangyuan.data.dto.PageQuery
import ink.qingshuige.tangyuan.data.dto.PagedResponse
import ink.qingshuige.tangyuan.data.dto.UnreadCountResponse
import ink.qingshuige.tangyuan.data.dto.pageParams
import io.ktor.client.request.parameter

class NotificationApi(private val api: ApiClient) {
    suspend fun list(
        unreadOnly: Boolean = false,
        query: PageQuery = PageQuery(),
    ): Result<PagedResponse<NotificationResponse>> =
        api.get("notification/list") {
            parameter("unreadOnly", unreadOnly)
            pageParams(query)
        }

    suspend fun getUnreadCount(): Result<UnreadCountResponse> =
        api.get("notification/unread-count")

    suspend fun markAsRead(id: Long): Result<Unit> =
        api.post("notification/$id/read")

    suspend fun markAllAsRead(): Result<Unit> =
        api.post("notification/read-all")
}
