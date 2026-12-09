package id.neotica.domain.remote

import id.neotica.domain.ApiResult
import id.neotica.domain.model.chat.Friend
import id.neotica.domain.model.chat.FriendRequest

interface FriendRepository {
    suspend fun getFriends(): ApiResult<List<Friend>>
    suspend fun getFriendRequests(): ApiResult<List<FriendRequest>>
    suspend fun sendFriendRequest(username: String): ApiResult<FriendRequest>
    suspend fun acceptFriendRequest(requestId: String): ApiResult<Friend>
    suspend fun declineOrCancelFriendRequest(requestId: String): ApiResult<Unit>
    suspend fun unfriend(userId: String): ApiResult<Unit>
}
