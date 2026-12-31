package ink.qingshuige.tangyuan.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CategoryResponse(
    val id: Long,
    val name: String,
    val description: String = "",
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class CategoryStatsResponse(
    val categoryId: Long,
    val totalPostCount: Long,
    val last24HoursPostCount: Long,
    val last7DaysPostCount: Long,
)

@Serializable
data class CreateCategoryRequest(
    val name: String,
    val description: String = "",
)

@Serializable
data class UpdateCategoryRequest(
    val name: String,
    val description: String = "",
)
