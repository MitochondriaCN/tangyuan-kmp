package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.data.dto.CreatePostRequest
import ink.qingshuige.tangyuan.data.dto.PageQuery
import ink.qingshuige.tangyuan.data.dto.PagedResponse
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.data.dto.RecommendPostsRequest
import ink.qingshuige.tangyuan.data.dto.pageParams
import io.ktor.client.request.parameter

class PostApi(private val api: ApiClient) {
    suspend fun getById(id: Long): Result<PostResponse> =
        api.get("post/$id")

    suspend fun getLatestNotice(): Result<PostResponse> =
        api.get("post/notice/latest")

    suspend fun getRandom(count: Int = 10): Result<List<PostResponse>> =
        api.get("post/random") {
            parameter("count", count.coerceIn(1, 20))
        }

    suspend fun listByCategory(
        categoryId: Long,
        query: PageQuery = PageQuery(),
    ): Result<PagedResponse<PostResponse>> =
        api.get("post/category/$categoryId") {
            pageParams(query)
        }

    suspend fun listByUser(
        userId: Long,
        query: PageQuery = PageQuery(),
    ): Result<PagedResponse<PostResponse>> =
        api.get("post/user/$userId") {
            pageParams(query)
        }

    suspend fun create(request: CreatePostRequest): Result<PostResponse> =
        api.post("post/create", body = request)

    suspend fun delete(id: Long): Result<Unit> =
        api.delete("post/$id")

    suspend fun deleteAny(id: Long): Result<Unit> =
        api.delete("post/any/$id")

    suspend fun recommend(request: RecommendPostsRequest): Result<List<PostResponse>> =
        api.post("philotaxis/recommend", body = request)

    suspend fun getByWeek(
        weeksAgo: Int,
        sectionId: Int? = null,
        count: Int = 20,
    ): Result<List<PostResponse>> =
        api.get("philotaxis/week/${weeksAgo.coerceIn(0, 520)}") {
            sectionId?.let { parameter("sectionId", it) }
            parameter("count", count.coerceIn(1, 50))
        }
}
