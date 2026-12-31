package ink.qingshuige.tangyuan.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class NotificationResponse(
    val id: Long,
    val type: String,
    val actorUserId: Long? = null,
    val actorNickname: String? = null,
    val actorAvatarGuid: String? = null,
    val sourceType: String,
    val sourceId: Long,
    val isRead: Boolean,
    val createdAt: String,
) {
    val actionLabel: String
        get() = when (type) {
            "Comment" -> "评论了你的帖子"
            "Reply" -> "回复了你的评论"
            "Follow" -> "关注了你"
            "Mention" -> "在内容中提到了你"
            "Notice" -> "发布了新的社区公告"
            else -> "有新动态"
        }
}

@Serializable
data class UnreadCountResponse(
    val unreadCount: Long,
)
