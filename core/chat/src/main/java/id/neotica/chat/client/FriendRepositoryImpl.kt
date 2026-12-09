package id.neotica.chat.client

import id.neotica.domain.ApiResult
import id.neotica.domain.model.chat.Friend
import id.neotica.domain.model.chat.FriendRequest
import id.neotica.domain.model.chat.FriendRequestDirection
import id.neotica.domain.remote.FriendRepository
import id.neotica.domain.session.SessionRepository
import id.neotica.neoverse.utils.chatBaseUrl
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType

internal class FriendRepositoryImpl(
    private val client: HttpClient,
    private val session: SessionRepository,
) : FriendRepository {

    override suspend fun getFriends(): ApiResult<List<Friend>> = try {
        val response = authorizedRequest { token ->
            client.get("$chatBaseUrl/v1/friends") {
                bearer(token)
            }
        }
        if (response.status.isSuccess()) {
            ApiResult.Success(response.body<FriendListDto>().data.map { it.toDomain() })
        } else {
            ApiResult.Error(response.errorMessage())
        }
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Unable to load friends")
    }

    override suspend fun getFriendRequests(): ApiResult<List<FriendRequest>> = try {
        val response = authorizedRequest { token ->
            client.get("$chatBaseUrl/v1/friends/requests") {
                bearer(token)
            }
        }
        if (response.status.isSuccess()) {
            ApiResult.Success(response.body<FriendRequestListDto>().data.map { it.toDomain() })
        } else {
            ApiResult.Error(response.errorMessage())
        }
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Unable to load friend requests")
    }

    override suspend fun sendFriendRequest(username: String): ApiResult<FriendRequest> = try {
        val response = authorizedRequest { token ->
            client.post("$chatBaseUrl/v1/friends/requests") {
                bearer(token)
                contentType(ContentType.Application.Json)
                setBody(CreateFriendRequest(username))
            }
        }
        if (response.status.isSuccess()) {
            ApiResult.Success(response.body<FriendRequestDto>().toDomain())
        } else {
            ApiResult.Error(response.errorMessage())
        }
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Unable to send friend request")
    }

    override suspend fun acceptFriendRequest(requestId: String): ApiResult<Friend> = try {
        val response = authorizedRequest { token ->
            client.post("$chatBaseUrl/v1/friends/requests/$requestId/accept") {
                bearer(token)
            }
        }
        if (response.status.isSuccess()) {
            ApiResult.Success(response.body<FriendDto>().toDomain())
        } else {
            ApiResult.Error(response.errorMessage())
        }
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Unable to accept friend request")
    }

    override suspend fun declineOrCancelFriendRequest(requestId: String): ApiResult<Unit> = try {
        val response = authorizedRequest { token ->
            client.delete("$chatBaseUrl/v1/friends/requests/$requestId") {
                bearer(token)
            }
        }
        if (response.status.isSuccess()) ApiResult.Success(Unit)
        else ApiResult.Error(response.errorMessage())
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Unable to update friend request")
    }

    override suspend fun unfriend(userId: String): ApiResult<Unit> = try {
        val response = authorizedRequest { token ->
            client.delete("$chatBaseUrl/v1/friends/$userId") {
                bearer(token)
            }
        }
        if (response.status.isSuccess()) ApiResult.Success(Unit)
        else ApiResult.Error(response.errorMessage())
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Unable to remove friend")
    }

    private suspend fun authorizedRequest(
        request: suspend (String) -> HttpResponse,
    ): HttpResponse {
        val token = session.getAccessToken() ?: error("Not authenticated")
        val first = request(token)
        if (first.status != HttpStatusCode.Unauthorized) return first
        val refreshed = session.refreshAccessToken() ?: return first
        return request(refreshed)
    }

    private fun io.ktor.client.request.HttpRequestBuilder.bearer(token: String) {
        header(HttpHeaders.Authorization, "Bearer $token")
    }

    private fun HttpStatusCode.isSuccess(): Boolean = value in 200..299

    private suspend fun HttpResponse.errorMessage(): String {
        val error = try {
            body<ErrorDto>()
        } catch (_: Exception) {
            null
        }
        val mapped = when (error?.code) {
            "SELF_FRIEND" -> "You cannot add yourself."
            "ALREADY_FRIENDS" -> "You are already friends."
            "FRIEND_REQUEST_EXISTS" -> "A friend request already exists."
            "FRIEND_REQUEST_NOT_FOUND" -> "Friend request not found."
            "USER_NOT_FOUND" -> "User not found."
            "UNAUTHORIZED" -> "Session expired. Please sign in again."
            "RATE_LIMITED" -> "Too many requests. Try again later."
            else -> null
        }
        if (mapped != null) return mapped
        val message = error?.message.orEmpty()
        return message.ifBlank { "HTTP ${status.value}" }
    }
}

private fun FriendDto.toDomain() = Friend(
    id = id,
    username = username,
    avatarUrl = avatarUrl,
    friendsSince = friendsSince,
)

private fun FriendRequestDto.toDomain() = FriendRequest(
    id = id,
    peerId = peer.id,
    peerUsername = peer.username,
    peerAvatarUrl = peer.avatarUrl,
    direction = when (direction) {
        "incoming" -> FriendRequestDirection.INCOMING
        else -> FriendRequestDirection.OUTGOING
    },
    createdAt = createdAt,
)
