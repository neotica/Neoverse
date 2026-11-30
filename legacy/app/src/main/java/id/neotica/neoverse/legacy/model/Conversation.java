package id.neotica.neoverse.legacy.model;

import org.json.JSONObject;

/**
 * A 1:1 conversation returned by Nusk.
 */
public class Conversation {

    public final String id;
    public final String peerId;
    public final String peerUsername;
    public final String peerAvatarUrl;
    public final String lastMessage;
    public final long createdAt;
    public final long updatedAt;

    public Conversation(String id, String peerId, String peerUsername, String peerAvatarUrl,
                        String lastMessage, long createdAt, long updatedAt) {
        this.id = id;
        this.peerId = peerId;
        this.peerUsername = peerUsername;
        this.peerAvatarUrl = peerAvatarUrl;
        this.lastMessage = lastMessage;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Conversation fromJson(JSONObject json) {
        if (json == null) {
            return null;
        }
        String id = json.optString("id", "");
        if (id.length() == 0) {
            return null;
        }

        JSONObject peer = json.optJSONObject("peer");
        String peerId = peer == null ? "" : peer.optString("id", "");
        String peerUsername = peer == null ? "" : peer.optString("username", "");
        String peerAvatarUrl = peer == null || peer.isNull("avatarUrl")
                ? null
                : peer.optString("avatarUrl", null);

        String lastMessage = json.isNull("lastMessage")
                ? ""
                : json.optString("lastMessage", "");

        return new Conversation(
                id,
                peerId,
                peerUsername,
                peerAvatarUrl,
                lastMessage,
                json.optLong("createdAt", 0L),
                json.optLong("updatedAt", 0L)
        );
    }

    public String displayName() {
        return peerUsername == null || peerUsername.length() == 0 ? "Unknown" : peerUsername;
    }
}
