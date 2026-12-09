package id.neotica.chat.client

import kotlinx.serialization.Serializable

@Serializable
internal data class FriendDto(
    val id: String = "",
    val username: String = "",
    val avatarUrl: String? = null,
    val friendsSince: Long = 0L,
)

@Serializable
internal data class FriendListDto(
    val data: List<FriendDto> = emptyList(),
)

@Serializable
internal data class FriendRequestDto(
    val id: String = "",
    val peer: UserRefDto = UserRefDto(),
    val direction: String = "",
    val createdAt: Long = 0L,
)

@Serializable
internal data class FriendRequestListDto(
    val data: List<FriendRequestDto> = emptyList(),
)

@Serializable
internal data class CreateFriendRequest(
    val username: String,
)
