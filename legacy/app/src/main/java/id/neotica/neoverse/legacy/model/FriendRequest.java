package id.neotica.neoverse.legacy.model;

import org.json.JSONObject;

/**
 * A pending friend request returned by Nusk.
 */
public class FriendRequest {

    public final String id;
    public final String peerId;
    public final String peerUsername;
    public final String peerAvatarUrl;
    public final boolean incoming;
    public final long createdAt;

    public FriendRequest(String id, String peerId, String peerUsername, String peerAvatarUrl,
                         boolean incoming, long createdAt) {
        this.id = id;
        this.peerId = peerId;
        this.peerUsername = peerUsername;
        this.peerAvatarUrl = peerAvatarUrl;
        this.incoming = incoming;
        this.createdAt = createdAt;
    }

    public static FriendRequest fromJson(JSONObject json) {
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

        return new FriendRequest(
                id,
                peerId,
                peerUsername,
                peerAvatarUrl,
                "incoming".equals(json.optString("direction", "")),
                json.optLong("createdAt", 0L)
        );
    }

    public String displayName() {
        return peerUsername == null || peerUsername.length() == 0 ? "Unknown" : peerUsername;
    }
}
