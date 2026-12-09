package id.neotica.friend

import id.neotica.domain.model.chat.Conversation
import id.neotica.domain.model.chat.Friend
import id.neotica.domain.model.chat.FriendRequest

data class FriendState(
    val friends: List<Friend> = emptyList(),
    val requests: List<FriendRequest> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val isAddDialogVisible: Boolean = false,
    val addUsername: String = "",
    val isSending: Boolean = false,
    val toastMessage: String? = null,
)

sealed class FriendEvent {
    data object RequireLogin : FriendEvent()
    data class OpenConversation(val conversation: Conversation) : FriendEvent()
}
