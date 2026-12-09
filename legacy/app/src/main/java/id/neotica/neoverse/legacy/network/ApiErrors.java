package id.neotica.neoverse.legacy.network;

import org.json.JSONObject;

/**
 * Maps server error payloads to user-facing messages.
 */
public final class ApiErrors {

    private ApiErrors() {
    }

    public static String message(RawHttpResponse response, String fallback) {
        if (response == null) {
            return fallback;
        }
        if (response.networkError != null) {
            return "Unable to connect. Check your internet.";
        }

        String code = null;
        String message = null;
        if (response.body != null && response.body.length() > 0) {
            try {
                JSONObject json = new JSONObject(response.body);
                code = json.optString("code", null);
                message = json.optString("message", null);
            } catch (Exception ignored) {
                message = response.body.trim();
            }
        }

        if (code != null) {
            if ("USER_NOT_FOUND".equals(code)) {
                return "User not found.";
            }
            if ("SELF_CONVERSATION".equals(code)) {
                return "You cannot chat with yourself.";
            }
            if ("SELF_FRIEND".equals(code)) {
                return "You cannot add yourself.";
            }
            if ("ALREADY_FRIENDS".equals(code)) {
                return "You are already friends.";
            }
            if ("FRIEND_REQUEST_EXISTS".equals(code)) {
                return "A friend request already exists.";
            }
            if ("FRIEND_REQUEST_NOT_FOUND".equals(code)) {
                return "Friend request not found.";
            }
            if ("RATE_LIMITED".equals(code)) {
                return "Too many requests. Try again later.";
            }
            if ("EMPTY_MESSAGE".equals(code)) {
                return "Message cannot be empty.";
            }
            if ("NOT_A_MEMBER".equals(code)) {
                return "You are not part of this conversation.";
            }
            if ("CONVERSATION_NOT_FOUND".equals(code)) {
                return "Conversation not found.";
            }
            if ("UNAUTHORIZED".equals(code)) {
                return "Session expired. Please sign in again.";
            }
        }

        if (message != null && message.length() > 0 && message.length() <= 300) {
            return message;
        }

        if (response.statusCode == 401) {
            return "Session expired. Please sign in again.";
        }
        if (response.statusCode == 403) {
            return "You do not have access to this conversation.";
        }
        if (response.statusCode == 429) {
            return "Too many requests. Try again later.";
        }
        if (response.statusCode >= 500) {
            return "Server error. Try again later.";
        }
        return fallback;
    }

    public static String message(String body, String fallback) {
        return message(new RawHttpResponse(0, body, null), fallback);
    }
}
