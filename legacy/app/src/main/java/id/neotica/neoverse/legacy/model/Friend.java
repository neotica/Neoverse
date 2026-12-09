package id.neotica.neoverse.legacy.model;

import org.json.JSONObject;

/**
 * An accepted friend returned by Nusk.
 */
public class Friend {

    public final String id;
    public final String username;
    public final String avatarUrl;
    public final long friendsSince;

    public Friend(String id, String username, String avatarUrl, long friendsSince) {
        this.id = id;
        this.username = username;
        this.avatarUrl = avatarUrl;
        this.friendsSince = friendsSince;
    }

    public static Friend fromJson(JSONObject json) {
        if (json == null) {
            return null;
        }
        String id = json.optString("id", "");
        if (id.length() == 0) {
            return null;
        }
        return new Friend(
                id,
                json.optString("username", ""),
                json.isNull("avatarUrl") ? null : json.optString("avatarUrl", null),
                json.optLong("friendsSince", 0L)
        );
    }

    public String displayName() {
        return username == null || username.length() == 0 ? "Unknown" : username;
    }
}
