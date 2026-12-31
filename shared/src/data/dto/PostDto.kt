package ink.qingshuige.tangyuan.data.dto

import kotlinx.serialization.Serializable

object PostSections {
    const val NOTICE: Int = 0
    const val NORMAL: Int = 1
}

@Serializable
data class PostResponse(
    val id: Long,
    val authorId: Long,
    val authorNickname: String,
    val authorAvatarGuid: String? = null,
    val categoryId: Long,
    val categoryName: String,
    val sectionId: Int,
    val content: String,
    val imageGuids: List<String> = emptyList(),
    val isVisible: Boolean = true,
    val createdAt: String,
) {
    val isNotice: Boolean
        get() = sectionId == PostSections.NOTICE
}

@Serializable
data class CreatePostRequest(
    val categoryId: Long,
    val sectionId: Int = PostSections.NORMAL,
    val content: String,
    val imageGuids: List<String>? = null,
)

@Serializable
data class RecommendPostsRequest(
    val sectionId: Int = PostSections.NORMAL,
    val count: Int = 20,
    val excludePostIds: List<Long>? = null,
    val categoryBalanced: Boolean = false,
)
