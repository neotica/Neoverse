package id.neotica.neoverse.legacy.feature.friends.data;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import id.neotica.neoverse.legacy.feature.auth.data.SessionManager;
import id.neotica.neoverse.legacy.model.Friend;
import id.neotica.neoverse.legacy.model.FriendRequest;
import id.neotica.neoverse.legacy.network.ApiHttpClient;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.RawHttpResponse;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class FriendRepositoryImplTest {

    @Mock SessionManager sessionManager;

    private FakeHttpClient http;
    private FriendRepositoryImpl repository;

    private static class CapturedRequest {
        String method;
        String url;
        String body;
        Map<String, String> headers;

        String authorization() {
            return headers == null ? null : headers.get("Authorization");
        }
    }

    private static class FakeHttpClient extends ApiHttpClient {
        final List<CapturedRequest> requests = new ArrayList<CapturedRequest>();
        final List<RawHttpResponse> responses = new ArrayList<RawHttpResponse>();

        @Override
        public RawHttpResponse request(String method, String url, String body,
                                       Map<String, String> headers) {
            CapturedRequest request = new CapturedRequest();
            request.method = method;
            request.url = url;
            request.body = body;
            request.headers = headers == null
                    ? null
                    : new HashMap<String, String>(headers);
            requests.add(request);
            if (responses.isEmpty()) {
                return RawHttpResponse.networkError("no response queued");
            }
            return responses.remove(0);
        }
    }

    @Before
    public void setUp() {
        http = new FakeHttpClient();
        when(sessionManager.getValidAccessToken()).thenReturn("token");
        repository = new FriendRepositoryImpl(http, sessionManager);
    }

    @Test
    public void getFriends_parsesList() {
        http.responses.add(new RawHttpResponse(200,
                "{\"data\":[{\"id\":\"f1\",\"username\":\"jdoe\","
                        + "\"avatarUrl\":null,\"friendsSince\":123}]}", null));

        ApiResult<List<Friend>> result = repository.getFriends();

        assertTrue(result.isSuccess());
        assertEquals(1, result.data.size());
        assertEquals("jdoe", result.data.get(0).username);
        assertEquals(123L, result.data.get(0).friendsSince);
        assertTrue(http.requests.get(0).url.endsWith("/v1/friends"));
        assertEquals("Bearer token", http.requests.get(0).authorization());
    }

    @Test
    public void getFriendRequests_parsesDirection() {
        http.responses.add(new RawHttpResponse(200,
                "{\"data\":[{\"id\":\"r1\",\"peer\":{\"id\":\"u2\","
                        + "\"username\":\"alex\",\"avatarUrl\":null},"
                        + "\"direction\":\"incoming\",\"createdAt\":99}]}", null));

        ApiResult<List<FriendRequest>> result = repository.getFriendRequests();

        assertTrue(result.isSuccess());
        assertEquals("alex", result.data.get(0).peerUsername);
        assertTrue(result.data.get(0).incoming);
    }

    @Test
    public void sendFriendRequest_postsUsername() {
        http.responses.add(new RawHttpResponse(201,
                "{\"id\":\"r1\",\"peer\":{\"id\":\"u2\",\"username\":\"alex\"},"
                        + "\"direction\":\"outgoing\",\"createdAt\":99}", null));

        ApiResult<FriendRequest> result = repository.sendFriendRequest("alex");

        assertTrue(result.isSuccess());
        assertFalse(result.data.incoming);
        assertEquals("POST", http.requests.get(0).method);
        assertTrue(http.requests.get(0).body.contains("\"username\":\"alex\""));
    }

    @Test
    public void acceptFriendRequest_returnsFriend() {
        http.responses.add(new RawHttpResponse(200,
                "{\"id\":\"u2\",\"username\":\"alex\",\"avatarUrl\":null,"
                        + "\"friendsSince\":99}", null));

        ApiResult<Friend> result = repository.acceptFriendRequest("r1");

        assertTrue(result.isSuccess());
        assertEquals("alex", result.data.username);
        assertTrue(http.requests.get(0).url.endsWith("/v1/friends/requests/r1/accept"));
    }

    @Test
    public void declineAndUnfriend_acceptNoContent() {
        http.responses.add(new RawHttpResponse(204, "", null));
        http.responses.add(new RawHttpResponse(204, "", null));

        assertTrue(repository.declineOrCancelFriendRequest("r1").isSuccess());
        assertTrue(repository.unfriend("u2").isSuccess());
        assertEquals("DELETE", http.requests.get(0).method);
        assertEquals("DELETE", http.requests.get(1).method);
    }

    @Test
    public void conflict_mapsFriendError() {
        http.responses.add(new RawHttpResponse(409,
                "{\"code\":\"FRIEND_REQUEST_EXISTS\",\"message\":\"pending\"}", null));

        ApiResult<FriendRequest> result = repository.sendFriendRequest("alex");

        assertFalse(result.isSuccess());
        assertEquals("A friend request already exists.", result.errorMessage);
    }
}
