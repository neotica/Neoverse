package id.neotica.neoverse.legacy.feature.auth.data;

import org.json.JSONObject;

/**
 * Access/refresh token pair plus optional account identity.
 */
public class AuthSession {

    public final String token;
    public final String refreshToken;
    public final long expirationTime;
    public final String userId;
    public final String username;

    public AuthSession(String token, String refreshToken, long expirationTime,
                       String userId, String username) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.expirationTime = expirationTime;
        this.userId = userId;
        this.username = username;
    }

    public static AuthSession fromJson(JSONObject json) {
        if (json == null) {
            return null;
        }
        String token = json.optString("token", "");
        if (token.length() == 0) {
            return null;
        }
        return new AuthSession(
                token,
                json.optString("refreshToken", ""),
                json.optLong("expirationTime", 0L),
                "",
                ""
        );
    }

    public AuthSession withUserInfo(String newUserId, String newUsername) {
        return new AuthSession(token, refreshToken, expirationTime, newUserId, newUsername);
    }
}
