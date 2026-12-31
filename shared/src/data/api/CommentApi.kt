package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.data.dto.CommentResponse
import ink.qingshuige.tangyuan.data.dto.CreateCommentRequest
import ink.qingshuige.tangyuan.data.dto.PageQuery
import ink.qingshuige.tangyuan.data.dto.PagedResponse
import ink.qingshuige.tangyuan.data.dto.pageParams
import io.ktor.client.request.parameter

class CommentApi(private val api: ApiClient) {
    suspend fun getById(id: Long): Result<CommentResponse> =
        api.get("comment/$id")

    suspend fun listByPost(
        postId: Long,
        topLevelOnly: Boolean = true,
        query: PageQuery = PageQuery(),
    ): Result<PagedResponse<CommentResponse>> =
        api.get("comment/post/$postId") {
            parameter("topLevelOnly", topLevelOnly)
            pageParams(query)
        }

    suspend fun listReplies(
        parentCommentId: Long,
        query: PageQuery = PageQuery(page = 1, pageSize = 50),
    ): Result<PagedResponse<CommentResponse>> =
        api.get("comment/$parentCommentId/replies") {
            pageParams(query)
        }

    suspend fun create(request: CreateCommentRequest): Result<CommentResponse> =
        api.post("comment/create", body = request)

    suspend fun delete(id: Long): Result<Unit> =
        api.delete("comment/$id")

    suspend fun deleteAny(id: Long): Result<Unit> =
        api.delete("comment/any/$id")
}
