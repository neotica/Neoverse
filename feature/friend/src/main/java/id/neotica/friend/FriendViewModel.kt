package id.neotica.friend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.neotica.domain.ApiResult
import id.neotica.domain.model.chat.Conversation
import id.neotica.domain.model.chat.Friend
import id.neotica.domain.model.chat.FriendRequest
import id.neotica.domain.model.chat.FriendRequestDirection
import id.neotica.domain.remote.ConversationRepository
import id.neotica.domain.remote.FriendRepository
import id.neotica.domain.session.SessionRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FriendViewModel(
    private val friendRepository: FriendRepository,
    private val conversationRepository: ConversationRepository,
    private val session: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FriendState())
    val state = _state.asStateFlow()

    private val _events = Channel<FriendEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun load() {
        if (!session.isLoggedIn()) {
            _events.trySend(FriendEvent.RequireLogin)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val friendsResult = friendRepository.getFriends()
            val requestsResult = friendRepository.getFriendRequests()

            val friends = (friendsResult as? ApiResult.Success)?.data.orEmpty()
            val requests = (requestsResult as? ApiResult.Success)?.data.orEmpty()
            val error = when {
                friendsResult is ApiResult.Error -> friendsResult.errorMessage
                requestsResult is ApiResult.Error -> requestsResult.errorMessage
                else -> null
            }

            _state.update {
                it.copy(
                    friends = friends,
                    requests = requests,
                    isLoading = false,
                    error = error,
                )
            }
        }
    }

    fun onAddDialogOpen() {
        _state.update { it.copy(isAddDialogVisible = true, addUsername = "") }
    }

    fun onAddDialogDismiss() {
        if (_state.value.isSending) return
        _state.update { it.copy(isAddDialogVisible = false) }
    }

    fun onAddUsernameChange(value: String) {
        _state.update { it.copy(addUsername = value) }
    }

    fun sendFriendRequest() {
        val username = _state.value.addUsername.trim()
        if (username.isEmpty()) {
            _state.update { it.copy(toastMessage = "Enter a username.") }
            return
        }
        if (_state.value.isSending) return

        viewModelScope.launch {
            _state.update { it.copy(isSending = true) }
            when (val result = friendRepository.sendFriendRequest(username)) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            isSending = false,
                            isAddDialogVisible = false,
                            addUsername = "",
                            toastMessage = "Friend request sent.",
                        )
                    }
                    load()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isSending = false,
                            toastMessage = result.errorMessage ?: "Unable to send friend request.",
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun acceptRequest(request: FriendRequest) {
        viewModelScope.launch {
            when (val result = friendRepository.acceptFriendRequest(request.id)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(toastMessage = "Friend added.") }
                    load()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(toastMessage = result.errorMessage ?: "Unable to accept request.")
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun declineOrCancelRequest(request: FriendRequest) {
        viewModelScope.launch {
            when (val result = friendRepository.declineOrCancelFriendRequest(request.id)) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            toastMessage = if (request.direction == FriendRequestDirection.INCOMING) {
                                "Request declined."
                            } else {
                                "Request cancelled."
                            }
                        )
                    }
                    load()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(toastMessage = result.errorMessage ?: "Unable to update request.")
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun unfriend(friend: Friend) {
        viewModelScope.launch {
            when (val result = friendRepository.unfriend(friend.id)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(toastMessage = "Friend removed.") }
                    load()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(toastMessage = result.errorMessage ?: "Unable to remove friend.")
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun startChat(friend: Friend) {
        viewModelScope.launch {
            when (val result = conversationRepository.getOrCreateConversation(friend.username)) {
                is ApiResult.Success -> {
                    result.data?.let { conversation ->
                        _events.send(FriendEvent.OpenConversation(conversation))
                    }
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(toastMessage = result.errorMessage ?: "Unable to start chat.")
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun onToastDismissed() {
        _state.update { it.copy(toastMessage = null) }
    }
}
