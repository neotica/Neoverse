package id.neotica.domain.model.chat

enum class FriendRequestDirection {
    INCOMING,
    OUTGOING,
}

data class Friend(
    val id: String = "",
    val username: String = "",
    val avatarUrl: String? = null,
    val friendsSince: Long = 0L,
)

data class FriendRequest(
    val id: String = "",
    val peerId: String = "",
    val peerUsername: String = "",
    val peerAvatarUrl: String? = null,
    val direction: FriendRequestDirection = FriendRequestDirection.OUTGOING,
    val createdAt: Long = 0L,
)
