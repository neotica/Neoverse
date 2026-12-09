package id.neotica.friend

import id.neotica.domain.ApiResult
import id.neotica.domain.model.chat.ChatMessage
import id.neotica.domain.model.chat.Conversation
import id.neotica.domain.model.chat.Friend
import id.neotica.domain.model.chat.FriendRequest
import id.neotica.domain.model.chat.FriendRequestDirection
import id.neotica.domain.remote.ConversationRepository
import id.neotica.domain.remote.FriendRepository
import id.neotica.domain.session.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FriendViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var friendRepository: FakeFriendRepository
    private lateinit var conversationRepository: FakeConversationRepository
    private lateinit var viewModel: FriendViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        friendRepository = FakeFriendRepository()
        conversationRepository = FakeConversationRepository()
        viewModel = FriendViewModel(
            friendRepository = friendRepository,
            conversationRepository = conversationRepository,
            session = FakeSession(),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun load_populatesFriendsAndRequests() {
        friendRepository.friends = listOf(Friend(id = "u1", username = "jdoe"))
        friendRepository.requests = listOf(
            FriendRequest(id = "r1", peerUsername = "alex", direction = FriendRequestDirection.INCOMING),
        )

        viewModel.load()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(1, viewModel.state.value.friends.size)
        assertEquals(1, viewModel.state.value.requests.size)
    }

    @Test
    fun sendFriendRequest_trimsUsernameAndClosesDialog() = runTest(dispatcher) {
        viewModel.onAddDialogOpen()
        viewModel.onAddUsernameChange("  alex  ")

        viewModel.sendFriendRequest()

        assertEquals("alex", friendRepository.sentUsername)
        assertFalse(viewModel.state.value.isAddDialogVisible)
        assertEquals("Friend request sent.", viewModel.state.value.toastMessage)
    }

    @Test
    fun acceptRequest_reloadsFriends() = runTest(dispatcher) {
        val request = FriendRequest(
            id = "r1",
            peerUsername = "alex",
            direction = FriendRequestDirection.INCOMING,
        )

        viewModel.acceptRequest(request)

        assertEquals("r1", friendRepository.acceptedRequestId)
        assertEquals("Friend added.", viewModel.state.value.toastMessage)
    }

    @Test
    fun startChat_emitsConversation() = runTest(dispatcher) {
        val friend = Friend(id = "u1", username = "jdoe")
        conversationRepository.conversation = Conversation(
            id = "c1",
            peerId = "u1",
            peerUsername = "jdoe",
        )

        viewModel.startChat(friend)

        val event = viewModel.events.first()
        assertTrue(event is FriendEvent.OpenConversation)
        assertEquals(
            "c1",
            (event as FriendEvent.OpenConversation).conversation.id,
        )
    }

    private class FakeFriendRepository : FriendRepository {
        var friends: List<Friend> = emptyList()
        var requests: List<FriendRequest> = emptyList()
        var sentUsername: String? = null
        var acceptedRequestId: String? = null

        override suspend fun getFriends(): ApiResult<List<Friend>> = ApiResult.Success(friends)
        override suspend fun getFriendRequests(): ApiResult<List<FriendRequest>> =
            ApiResult.Success(requests)

        override suspend fun sendFriendRequest(username: String): ApiResult<FriendRequest> {
            sentUsername = username
            return ApiResult.Success(FriendRequest(id = "r1", peerUsername = username))
        }

        override suspend fun acceptFriendRequest(requestId: String): ApiResult<Friend> {
            acceptedRequestId = requestId
            return ApiResult.Success(Friend(id = "u1", username = "alex"))
        }

        override suspend fun declineOrCancelFriendRequest(requestId: String): ApiResult<Unit> =
            ApiResult.Success(Unit)

        override suspend fun unfriend(userId: String): ApiResult<Unit> = ApiResult.Success(Unit)
    }

    private class FakeConversationRepository : ConversationRepository {
        var conversation = Conversation()

        override suspend fun getConversations(): ApiResult<List<Conversation>> =
            ApiResult.Success(emptyList())

        override suspend fun getOrCreateConversation(username: String): ApiResult<Conversation> =
            ApiResult.Success(conversation)

        override fun getMessages(conversationId: String): Flow<List<ChatMessage>> = emptyFlow()

        override suspend fun sendMessage(
            conversationId: String,
            clientMessageId: String,
            body: String,
        ): ApiResult<ChatMessage> = ApiResult.Error("unused")

        override suspend fun deleteConversation(conversationId: String): ApiResult<Unit> =
            ApiResult.Success(Unit)

        override suspend fun deleteMyChatData(): ApiResult<Unit> = ApiResult.Success(Unit)
    }

    private class FakeSession : SessionRepository {
        override fun getUserId(): String = "me"
        override fun getUsername(): String = "me"
        override fun isLoggedIn(): Boolean = true
        override suspend fun getAccessToken(): String = "token"
        override suspend fun refreshAccessToken(): String = "fresh"
        override suspend fun clearSession() = Unit
    }
}
