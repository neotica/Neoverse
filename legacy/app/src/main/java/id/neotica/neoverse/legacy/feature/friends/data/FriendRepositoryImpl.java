package id.neotica.neoverse.legacy.feature.friends.data;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import id.neotica.neoverse.legacy.BuildConfig;
import id.neotica.neoverse.legacy.feature.auth.data.SessionManager;
import id.neotica.neoverse.legacy.model.Friend;
import id.neotica.neoverse.legacy.model.FriendRequest;
import id.neotica.neoverse.legacy.network.ApiErrors;
import id.neotica.neoverse.legacy.network.ApiHttpClient;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.RawHttpResponse;

public class FriendRepositoryImpl implements FriendRepository {

    private final ApiHttpClient http;
    private final SessionManager sessionManager;

    public FriendRepositoryImpl(ApiHttpClient http, SessionManager sessionManager) {
        this.http = http;
        this.sessionManager = sessionManager;
    }

    @Override
    public ApiResult<List<Friend>> getFriends() {
        RawHttpResponse response = authorizedRequest(
                "GET", BuildConfig.CHAT_BASE_URL + "/v1/friends", null);
        if (response.networkError != null || !response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to load friends"),
                    response.statusCode);
        }
        try {
            JSONArray data = new JSONObject(response.body).optJSONArray("data");
            List<Friend> friends = new ArrayList<Friend>();
            if (data != null) {
                for (int i = 0; i < data.length(); i++) {
                    Friend friend = Friend.fromJson(data.optJSONObject(i));
                    if (friend != null) {
                        friends.add(friend);
                    }
                }
            }
            return ApiResult.success(friends, response.statusCode);
        } catch (Exception e) {
            return ApiResult.error("Unable to parse friends", response.statusCode);
        }
    }

    @Override
    public ApiResult<List<FriendRequest>> getFriendRequests() {
        RawHttpResponse response = authorizedRequest(
                "GET", BuildConfig.CHAT_BASE_URL + "/v1/friends/requests", null);
        if (response.networkError != null || !response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to load friend requests"),
                    response.statusCode);
        }
        try {
            JSONArray data = new JSONObject(response.body).optJSONArray("data");
            List<FriendRequest> requests = new ArrayList<FriendRequest>();
            if (data != null) {
                for (int i = 0; i < data.length(); i++) {
                    FriendRequest request = FriendRequest.fromJson(data.optJSONObject(i));
                    if (request != null) {
                        requests.add(request);
                    }
                }
            }
            return ApiResult.success(requests, response.statusCode);
        } catch (Exception e) {
            return ApiResult.error("Unable to parse friend requests", response.statusCode);
        }
    }

    @Override
    public ApiResult<FriendRequest> sendFriendRequest(String username) {
        String payload;
        try {
            JSONObject json = new JSONObject();
            json.put("username", username);
            payload = json.toString();
        } catch (Exception e) {
            return ApiResult.error("Unable to create request");
        }

        RawHttpResponse response = authorizedRequest(
                "POST", BuildConfig.CHAT_BASE_URL + "/v1/friends/requests", payload);
        if (response.networkError != null || !response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to send friend request"),
                    response.statusCode);
        }
        try {
            FriendRequest request = FriendRequest.fromJson(new JSONObject(response.body));
            if (request == null) {
                return ApiResult.error("Unable to parse friend request", response.statusCode);
            }
            return ApiResult.success(request, response.statusCode);
        } catch (Exception e) {
            return ApiResult.error("Unable to parse friend request", response.statusCode);
        }
    }

    @Override
    public ApiResult<Friend> acceptFriendRequest(String requestId) {
        RawHttpResponse response = authorizedRequest(
                "POST",
                BuildConfig.CHAT_BASE_URL + "/v1/friends/requests/" + requestId + "/accept",
                null);
        if (response.networkError != null || !response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to accept friend request"),
                    response.statusCode);
        }
        try {
            Friend friend = Friend.fromJson(new JSONObject(response.body));
            if (friend == null) {
                return ApiResult.error("Unable to parse friend", response.statusCode);
            }
            return ApiResult.success(friend, response.statusCode);
        } catch (Exception e) {
            return ApiResult.error("Unable to parse friend", response.statusCode);
        }
    }

    @Override
    public ApiResult<Void> declineOrCancelFriendRequest(String requestId) {
        RawHttpResponse response = authorizedRequest(
                "DELETE",
                BuildConfig.CHAT_BASE_URL + "/v1/friends/requests/" + requestId,
                null);
        if (response.networkError != null || !response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to update friend request"),
                    response.statusCode);
        }
        return ApiResult.success(null, response.statusCode);
    }

    @Override
    public ApiResult<Void> unfriend(String userId) {
        RawHttpResponse response = authorizedRequest(
                "DELETE", BuildConfig.CHAT_BASE_URL + "/v1/friends/" + userId, null);
        if (response.networkError != null || !response.isSuccess()) {
            return ApiResult.error(ApiErrors.message(response, "Unable to remove friend"),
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
