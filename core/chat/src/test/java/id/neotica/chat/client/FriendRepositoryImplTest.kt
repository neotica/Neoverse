package id.neotica.chat.client

import id.neotica.domain.ApiResult
import id.neotica.domain.model.chat.FriendRequestDirection
import id.neotica.domain.session.SessionRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendRepositoryImplTest {

    private class FakeSession : SessionRepository {
        override fun getUserId(): String = "me"
        override fun getUsername(): String = "me"
        override fun isLoggedIn(): Boolean = true
        override suspend fun getAccessToken(): String = "token"
        override suspend fun refreshAccessToken(): String = "fresh"
        override suspend fun clearSession() = Unit
    }

    private fun client(engine: MockEngine): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun getFriends_parsesListAndSendsBearer() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/nusk/v1/friends", request.url.encodedPath)
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            respond(
                content = "{\"data\":[{\"id\":\"f1\",\"username\":\"jdoe\"," +
                        "\"avatarUrl\":null,\"friendsSince\":123}]}",
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val repository = FriendRepositoryImpl(client(engine), FakeSession())

        val result = repository.getFriends()

        assertTrue(result is ApiResult.Success)
        assertEquals("jdoe", result.data?.first()?.username)
        assertEquals(123L, result.data?.first()?.friendsSince)
    }

    @Test
    fun getFriendRequests_parsesDirection() = runTest {
        val engine = MockEngine {
            respond(
                content = "{\"data\":[{\"id\":\"r1\",\"peer\":{\"id\":\"u2\"," +
                        "\"username\":\"alex\",\"avatarUrl\":null}," +
                        "\"direction\":\"incoming\",\"createdAt\":99}]}",
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val repository = FriendRepositoryImpl(client(engine), FakeSession())

        val result = repository.getFriendRequests()

        assertTrue(result is ApiResult.Success)
        assertEquals("alex", result.data?.first()?.peerUsername)
        assertEquals(FriendRequestDirection.INCOMING, result.data?.first()?.direction)
    }

    @Test
    fun sendFriendRequest_usesPostAndReturnsRequest() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/nusk/v1/friends/requests", request.url.encodedPath)
            respond(
                content = "{\"id\":\"r1\",\"peer\":{\"id\":\"u2\",\"username\":\"alex\"}," +
                        "\"direction\":\"outgoing\",\"createdAt\":99}",
                status = HttpStatusCode.Created,
                headers = jsonHeaders(),
            )
        }
        val repository = FriendRepositoryImpl(client(engine), FakeSession())

        val result = repository.sendFriendRequest("alex")

        assertTrue(result is ApiResult.Success)
        assertEquals("r1", result.data?.id)
        assertEquals(FriendRequestDirection.OUTGOING, result.data?.direction)
    }

    @Test
    fun acceptRequest_returnsFriend() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/nusk/v1/friends/requests/r1/accept", request.url.encodedPath)
            respond(
                content = "{\"id\":\"u2\",\"username\":\"alex\",\"avatarUrl\":null," +
                        "\"friendsSince\":99}",
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val repository = FriendRepositoryImpl(client(engine), FakeSession())

        val result = repository.acceptFriendRequest("r1")

        assertTrue(result is ApiResult.Success)
        assertEquals("alex", result.data?.username)
    }

    @Test
    fun declineAndUnfriend_acceptNoContent() = runTest {
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/nusk/v1/friends/requests/r1" -> {
                    assertEquals(HttpMethod.Delete, request.method)
                    respond("", HttpStatusCode.NoContent)
                }
                "/nusk/v1/friends/u2" -> {
                    assertEquals(HttpMethod.Delete, request.method)
                    respond("", HttpStatusCode.NoContent)
                }
                else -> error("unexpected ${request.url.encodedPath}")
            }
        }
        val repository = FriendRepositoryImpl(client(engine), FakeSession())

        assertTrue(repository.declineOrCancelFriendRequest("r1") is ApiResult.Success)
        assertTrue(repository.unfriend("u2") is ApiResult.Success)
    }

    @Test
    fun error_mapsFriendConflictCode() = runTest {
        val engine = MockEngine {
            respond(
                content = "{\"code\":\"FRIEND_REQUEST_EXISTS\",\"message\":\"pending\"}",
                status = HttpStatusCode.Conflict,
                headers = jsonHeaders(),
            )
        }
        val repository = FriendRepositoryImpl(client(engine), FakeSession())

        val result = repository.sendFriendRequest("alex")

        assertFalse(result is ApiResult.Success)
        assertEquals("A friend request already exists.", result.errorMessage)
    }

    @Test
    fun unauthorized_refreshesAndRetries() = runTest {
        var calls = 0
        val engine = MockEngine { request ->
            calls++
            if (calls == 1) {
                respond(
                    content = "{\"code\":\"UNAUTHORIZED\"}",
                    status = HttpStatusCode.Unauthorized,
                    headers = jsonHeaders(),
                )
            } else {
                assertEquals("Bearer fresh", request.headers[HttpHeaders.Authorization])
                respond(
                    content = "{\"data\":[]}",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            }
        }
        val repository = FriendRepositoryImpl(client(engine), FakeSession())

        val result = repository.getFriends()

        assertTrue(result is ApiResult.Success)
        assertEquals(2, calls)
    }
}
