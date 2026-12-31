package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.data.dto.CommentResponse
import ink.qingshuige.tangyuan.data.dto.PageQuery
import ink.qingshuige.tangyuan.data.dto.PagedResponse
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.data.dto.PublicUserDto
import ink.qingshuige.tangyuan.data.dto.pageParams
import io.ktor.client.request.parameter

class SearchApi(private val api: ApiClient) {
    suspend fun searchPosts(
        keyword: String,
        query: PageQuery = PageQuery(),
    ): Result<PagedResponse<PostResponse>> =
        api.get("search/posts") {
            parameter("keyword", keyword)
            pageParams(query)
        }

    suspend fun searchUsers(
        keyword: String,
        query: PageQuery = PageQuery(),
    ): Result<PagedResponse<PublicUserDto>> =
        api.get("search/users") {
            parameter("keyword", keyword)
            pageParams(query)
        }

    suspend fun searchComments(
        keyword: String,
        query: PageQuery = PageQuery(),
    ): Result<PagedResponse<CommentResponse>> =
        api.get("search/comments") {
            parameter("keyword", keyword)
            pageParams(query)
        }
}
