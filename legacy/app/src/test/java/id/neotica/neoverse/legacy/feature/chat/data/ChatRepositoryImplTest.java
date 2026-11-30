package id.neotica.neoverse.legacy.feature.chat.data;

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
import id.neotica.neoverse.legacy.model.ChatMessage;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ApiHttpClient;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.RawHttpResponse;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class ChatRepositoryImplTest {

    @Mock SessionManager sessionManager;

    private FakeHttpClient http;
    private ChatRepositoryImpl repository;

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
        repository = new ChatRepositoryImpl(http, sessionManager);
    }

    @Test
    public void getConversations_parsesListAndSendsBearerToken() {
        http.responses.add(new RawHttpResponse(200,
                "{\"data\":[{\"id\":\"c1\",\"peer\":{\"id\":\"u2\",\"username\":\"jdoe\"},"
                        + "\"lastMessage\":\"hi\",\"createdAt\":1,\"updatedAt\":2}]}", null));

        ApiResult<List<Conversation>> result = repository.getConversations();

        assertTrue(result.isSuccess());
        assertEquals(1, result.data.size());
        assertEquals("jdoe", result.data.get(0).peerUsername);
        assertEquals("GET", http.requests.get(0).method);
        assertTrue(http.requests.get(0).url.endsWith("/v1/conversations"));
        assertEquals("Bearer token", http.requests.get(0).authorization());
    }

    @Test
    public void unauthorized_refreshesAndRetriesOnce() {
        http.responses.add(new RawHttpResponse(401,
                "{\"code\":\"UNAUTHORIZED\",\"message\":\"expired\"}", null));
        http.responses.add(new RawHttpResponse(200, "{\"data\":[]}", null));
        when(sessionManager.forceRefreshAccessToken()).thenReturn("fresh");

        ApiResult<List<Conversation>> result = repository.getConversations();

        assertTrue(result.isSuccess());
        assertEquals(2, http.requests.size());
        assertEquals("Bearer fresh", http.requests.get(1).authorization());
        verify(sessionManager).forceRefreshAccessToken();
    }

    @Test
    public void unauthorized_withoutRefresh_returnsError() {
        http.responses.add(new RawHttpResponse(401,
                "{\"code\":\"UNAUTHORIZED\",\"message\":\"expired\"}", null));
        when(sessionManager.forceRefreshAccessToken()).thenReturn(null);

        ApiResult<List<Conversation>> result = repository.getConversations();

        assertFalse(result.isSuccess());
        assertEquals(401, result.statusCode);
        assertEquals(1, http.requests.size());
    }

    @Test
    public void getOrCreate_postsUsernameAndParsesConversation() {
        http.responses.add(new RawHttpResponse(200,
                "{\"id\":\"c1\",\"peer\":{\"id\":\"u2\",\"username\":\"jdoe\"}}", null));

        ApiResult<Conversation> result = repository.getOrCreateConversation("jdoe");

        assertTrue(result.isSuccess());
        assertEquals("c1", result.data.id);
        assertEquals("POST", http.requests.get(0).method);
        assertTrue(http.requests.get(0).body.contains("\"username\":\"jdoe\""));
    }

    @Test
    public void getOrCreate_mapsUserNotFound() {
        http.responses.add(new RawHttpResponse(404,
                "{\"code\":\"USER_NOT_FOUND\",\"message\":\"missing\"}", null));

        ApiResult<Conversation> result = repository.getOrCreateConversation("nobody");

        assertFalse(result.isSuccess());
        assertEquals("User not found.", result.errorMessage);
        assertEquals(404, result.statusCode);
    }

    @Test
    public void getMessages_usesCursorAndSortsAscending() {
        http.responses.add(new RawHttpResponse(200,
                "{\"data\":[{\"id\":\"m2\",\"conversationId\":\"c1\",\"senderId\":\"u2\","
                        + "\"body\":\"later\",\"createdAt\":20},"
                        + "{\"id\":\"m1\",\"conversationId\":\"c1\",\"senderId\":\"u2\","
                        + "\"body\":\"earlier\",\"createdAt\":10}]}", null));

        ApiResult<List<ChatMessage>> result = repository.getMessages("c1", "m0");

        assertTrue(result.isSuccess());
        assertEquals("m1", result.data.get(0).id);
        assertEquals("m2", result.data.get(1).id);
        assertTrue(http.requests.get(0).url.contains("/v1/conversations/c1/messages"));
        assertTrue(http.requests.get(0).url.contains("limit=50"));
        assertTrue(http.requests.get(0).url.contains("after=m0"));
    }

    @Test
    public void sendMessage_sendsClientIdAndBody() {
        http.responses.add(new RawHttpResponse(201,
                "{\"id\":\"m1\",\"conversationId\":\"c1\",\"senderId\":\"me\","
                        + "\"body\":\"hello\",\"createdAt\":1}", null));

        ApiResult<ChatMessage> result = repository.sendMessage("c1", "client-1", "hello");

        assertTrue(result.isSuccess());
        assertEquals("m1", result.data.id);
        assertEquals("POST", http.requests.get(0).method);
        assertTrue(http.requests.get(0).body.contains("\"clientMessageId\":\"client-1\""));
        assertTrue(http.requests.get(0).body.contains("\"body\":\"hello\""));
    }

    @Test
    public void deleteConversation_acceptsNoContent() {
        http.responses.add(new RawHttpResponse(204, "", null));

        ApiResult<Void> result = repository.deleteConversation("c1");

        assertTrue(result.isSuccess());
        assertEquals("DELETE", http.requests.get(0).method);
        assertTrue(http.requests.get(0).url.endsWith("/v1/conversations/c1"));
    }
}
