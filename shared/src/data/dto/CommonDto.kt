package ink.qingshuige.tangyuan.data.dto

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.parameter
import kotlinx.serialization.Serializable

data class PageQuery(
    val page: Int = 1,
    val pageSize: Int = 20,
)

fun HttpRequestBuilder.pageParams(query: PageQuery) {
    parameter("page", query.page)
    parameter("pageSize", query.pageSize)
}

@Serializable
data class PagedResponse<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Long,
) {
    val totalPages: Long
        get() = if (pageSize <= 0) 0 else (totalCount + pageSize - 1) / pageSize

    val hasNextPage: Boolean
        get() = page < totalPages
}
