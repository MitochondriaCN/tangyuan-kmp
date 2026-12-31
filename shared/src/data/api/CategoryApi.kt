package ink.qingshuige.tangyuan.data.api

import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.data.dto.CategoryResponse
import ink.qingshuige.tangyuan.data.dto.CategoryStatsResponse
import ink.qingshuige.tangyuan.data.dto.CreateCategoryRequest
import ink.qingshuige.tangyuan.data.dto.PageQuery
import ink.qingshuige.tangyuan.data.dto.PagedResponse
import ink.qingshuige.tangyuan.data.dto.UpdateCategoryRequest
import ink.qingshuige.tangyuan.data.dto.pageParams

class CategoryApi(private val api: ApiClient) {
    suspend fun getById(id: Long): Result<CategoryResponse> =
        api.get("category/$id")

    suspend fun list(query: PageQuery = PageQuery(page = 1, pageSize = 50)): Result<PagedResponse<CategoryResponse>> =
        api.get("category/list") {
            pageParams(query)
        }

    suspend fun getStats(id: Long): Result<CategoryStatsResponse> =
        api.get("category/$id/stats")

    suspend fun create(request: CreateCategoryRequest): Result<CategoryResponse> =
        api.post("category/create", body = request)

    suspend fun update(id: Long, request: UpdateCategoryRequest): Result<CategoryResponse> =
        api.put("category/$id", body = request)

    suspend fun delete(id: Long): Result<Unit> =
        api.delete("category/$id")
}
