package id.neotica.neoverse.legacy.model;

import org.json.JSONObject;

/**
 * A single plain-text chat message.
 */
public class ChatMessage {

    public final String id;
    public final String conversationId;
    public final String senderId;
    public final String body;
    public final long createdAt;

    public ChatMessage(String id, String conversationId, String senderId, String body,
                       long createdAt) {
        this.id = id;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.body = body;
        this.createdAt = createdAt;
    }

    public static ChatMessage fromJson(JSONObject json) {
        if (json == null) {
            return null;
        }
        String id = json.optString("id", "");
        String conversationId = json.optString("conversationId", "");
        if (id.length() == 0 || conversationId.length() == 0) {
            return null;
        }
        return new ChatMessage(
                id,
                conversationId,
                json.optString("senderId", ""),
                json.optString("body", ""),
                json.optLong("createdAt", 0L)
        );
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ChatMessage)) {
            return false;
        }
        ChatMessage message = (ChatMessage) other;
        return id != null && id.equals(message.id);
    }

    @Override
    public int hashCode() {
        return id == null ? 0 : id.hashCode();
    }
}
