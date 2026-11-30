package id.neotica.neoverse.legacy.feature.chat.data;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import id.neotica.neoverse.legacy.BuildConfig;
import id.neotica.neoverse.legacy.feature.auth.data.SessionManager;
import id.neotica.neoverse.legacy.model.ChatMessage;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ApiErrors;
import id.neotica.neoverse.legacy.network.ApiHttpClient;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.RawHttpResponse;

public class ChatRepositoryImpl implements ChatRepository {

    private static final int PAGE_LIMIT = 50;

    private final ApiHttpClient http;
    private final SessionManager sessionManager;

    public ChatRepositoryImpl(ApiHttpClient http, SessionManager sessionManager) {
        this.http = http;
        this.sessionManager = sessionManager;
    }

    @Override
    public ApiResult<List<Conversation>> getConversations() {
        RawHttpResponse response = authorizedRequest(
                "GET", BuildConfig.CHAT_BASE_URL + "/v1/conversations", null);
        if (response.networkError != null) {
            return ApiResult.error(ApiErrors.message(response, "Unable to load chats"),
                    response.statusCode);
        }
        if (!response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to load chats"),
                    response.statusCode);
        }
        try {
            JSONObject root = new JSONObject(response.body);
            JSONArray data = root.optJSONArray("data");
            List<Conversation> conversations = new ArrayList<Conversation>();
            if (data != null) {
                for (int i = 0; i < data.length(); i++) {
                    Conversation conversation = Conversation.fromJson(data.optJSONObject(i));
                    if (conversation != null) {
                        conversations.add(conversation);
                    }
                }
            }
            return ApiResult.success(conversations, response.statusCode);
        } catch (Exception e) {
            return ApiResult.error("Unable to parse chats", response.statusCode);
        }
    }

    @Override
    public ApiResult<Conversation> getOrCreateConversation(String username) {
        String payload;
        try {
            JSONObject json = new JSONObject();
            json.put("username", username);
            payload = json.toString();
        } catch (Exception e) {
            return ApiResult.error("Unable to create request");
        }

        RawHttpResponse response = authorizedRequest(
                "POST", BuildConfig.CHAT_BASE_URL + "/v1/conversations", payload);
        if (response.networkError != null) {
            return ApiResult.error(ApiErrors.message(response, "Unable to start chat"),
                    response.statusCode);
        }
        if (!response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to start chat"),
                    response.statusCode);
        }
        try {
            Conversation conversation = Conversation.fromJson(new JSONObject(response.body));
            if (conversation == null) {
                return ApiResult.error("Unable to parse conversation", response.statusCode);
            }
            return ApiResult.success(conversation, response.statusCode);
        } catch (Exception e) {
            return ApiResult.error("Unable to parse conversation", response.statusCode);
        }
    }

    @Override
    public ApiResult<List<ChatMessage>> getMessages(String conversationId, String after) {
        String url = BuildConfig.CHAT_BASE_URL + "/v1/conversations/" + conversationId
                + "/messages?limit=" + PAGE_LIMIT;
        if (after != null && after.length() > 0) {
            try {
                url += "&after=" + URLEncoder.encode(after, "UTF-8");
            } catch (Exception ignored) {
            }
        }

        RawHttpResponse response = authorizedRequest("GET", url, null);
        if (response.networkError != null) {
            return ApiResult.error(ApiErrors.message(response, "Unable to load messages"),
                    response.statusCode);
        }
        if (!response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to load messages"),
                    response.statusCode);
        }
        try {
            JSONObject root = new JSONObject(response.body);
            JSONArray data = root.optJSONArray("data");
            List<ChatMessage> messages = new ArrayList<ChatMessage>();
            if (data != null) {
                for (int i = 0; i < data.length(); i++) {
                    ChatMessage message = ChatMessage.fromJson(data.optJSONObject(i));
                    if (message != null) {
                        messages.add(message);
                    }
                }
            }
            Collections.sort(messages, new Comparator<ChatMessage>() {
                @Override
                public int compare(ChatMessage left, ChatMessage right) {
                    if (left.createdAt == right.createdAt) {
                        return 0;
                    }
                    return left.createdAt < right.createdAt ? -1 : 1;
                }
            });
            return ApiResult.success(messages, response.statusCode);
        } catch (Exception e) {
            return ApiResult.error("Unable to parse messages", response.statusCode);
        }
    }

    @Override
    public ApiResult<ChatMessage> sendMessage(String conversationId, String clientMessageId,
                                              String body) {
        String payload;
        try {
            JSONObject json = new JSONObject();
            json.put("clientMessageId", clientMessageId);
            json.put("body", body);
            payload = json.toString();
        } catch (Exception e) {
            return ApiResult.error("Unable to create request");
        }

        RawHttpResponse response = authorizedRequest(
                "POST",
                BuildConfig.CHAT_BASE_URL + "/v1/conversations/" + conversationId + "/messages",
                payload);
        if (response.networkError != null) {
            return ApiResult.error(ApiErrors.message(response, "Unable to send message"),
                    response.statusCode);
        }
        if (!response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to send message"),
                    response.statusCode);
        }
        try {
            ChatMessage message = ChatMessage.fromJson(new JSONObject(response.body));
            if (message == null) {
                return ApiResult.error("Unable to parse message", response.statusCode);
            }
            return ApiResult.success(message, response.statusCode);
        } catch (Exception e) {
            return ApiResult.error("Unable to parse message", response.statusCode);
        }
    }

    @Override
    public ApiResult<Void> deleteConversation(String conversationId) {
        RawHttpResponse response = authorizedRequest(
                "DELETE",
                BuildConfig.CHAT_BASE_URL + "/v1/conversations/" + conversationId,
                null);
        if (response.networkError != null) {
            return ApiResult.error(ApiErrors.message(response, "Unable to delete chat"),
                    response.statusCode);
        }
        if (!response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to delete chat"),
                    response.statusCode);
        }
        return ApiResult.success(null, response.statusCode);
    }

    private RawHttpResponse authorizedRequest(String method, String url, String body) {
        String token = sessionManager.getValidAccessToken();
        if (token == null) {
            return unauthorizedResponse();
        }

        RawHttpResponse response = http.request(method, url, body, bearer(token));
        if (response.statusCode != 401) {
            return response;
        }

        String refreshed = sessionManager.forceRefreshAccessToken();
        if (refreshed == null) {
            return unauthorizedResponse();
        }
        return http.request(method, url, body, bearer(refreshed));
    }

    private RawHttpResponse unauthorizedResponse() {
        return new RawHttpResponse(401,
                "{\"code\":\"UNAUTHORIZED\",\"message\":\"Session expired. Please sign in again.\"}",
                null);
    }

    private Map<String, String> bearer(String token) {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Authorization", "Bearer " + token);
        return headers;
    }
}
