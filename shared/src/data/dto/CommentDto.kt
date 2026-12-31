package ink.qingshuige.tangyuan.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CommentResponse(
    val id: Long,
    val postId: Long,
    val parentCommentId: Long? = null,
    val authorId: Long,
    val authorNickname: String,
    val authorAvatarGuid: String? = null,
    val content: String,
    val imageGuid: String? = null,
    val createdAt: String,
)

@Serializable
data class CreateCommentRequest(
    val postId: Long,
    val parentCommentId: Long? = null,
    val content: String,
    val imageGuid: String? = null,
)
