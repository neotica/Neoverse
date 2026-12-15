package id.neotica.neoverse.legacy.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * SharedPreferences-backed account session storage.
 */
public class AuthManager {

    private static final String PREF_NAME = "NeoverseLegacyAuth";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_EXPIRATION_TIME = "expiration_time";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_OS_SSO_OPTED_OUT = "os_sso_opted_out";

    private final SharedPreferences prefs;

    public AuthManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public synchronized void saveSession(String token, String refreshToken, long expirationTime,
                                         String userId, String username) {
        SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .putLong(KEY_EXPIRATION_TIME, expirationTime)
                .putString(KEY_USER_ID, userId)
                .putString(KEY_USERNAME, username);
        if (token != null && token.length() > 0) {
            editor.putBoolean(KEY_OS_SSO_OPTED_OUT, false);
        }
        editor.commit();
    }

    public synchronized void saveTokens(String token, String refreshToken, long expirationTime) {
        SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .putLong(KEY_EXPIRATION_TIME, expirationTime);
        if (token != null && token.length() > 0) {
            editor.putBoolean(KEY_OS_SSO_OPTED_OUT, false);
        }
        editor.commit();
    }

    public synchronized void saveUserInfo(String userId, String username) {
        prefs.edit()
                .putString(KEY_USER_ID, userId)
                .putString(KEY_USERNAME, username)
                .commit();
    }

    public synchronized String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public synchronized String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    public synchronized long getExpirationTime() {
        return prefs.getLong(KEY_EXPIRATION_TIME, 0L);
    }

    public synchronized String getUserId() {
        return prefs.getString(KEY_USER_ID, null);
    }

    public synchronized String getUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    public synchronized boolean isLoggedIn() {
        String token = getToken();
        return token != null && token.length() > 0;
    }

    public synchronized boolean isOsSsoOptedOut() {
        return prefs.getBoolean(KEY_OS_SSO_OPTED_OUT, false);
    }

    public synchronized void setOsSsoOptedOut(boolean optedOut) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_OS_SSO_OPTED_OUT, optedOut);
        editor.commit();
    }

    public synchronized boolean isExpired() {
        return isExpiredAt(System.currentTimeMillis() / 1000L);
    }

    boolean isExpiredAt(long nowSeconds) {
        long expiration = getExpirationTime();
        if (expiration <= 0L) {
            return false;
        }
        return nowSeconds >= expiration - 60L;
    }

    public synchronized String getAuthorizationHeader() {
        String token = getToken();
        if (token != null && token.length() > 0) {
            return "Bearer " + token;
        }
        return null;
    }

    public synchronized Map<String, String> getAuthHeaders() {
        String token = getToken();
        if (token != null && token.length() > 0) {
            Map<String, String> headers = new HashMap<String, String>();
            headers.put("Authorization", "Bearer " + token);
            return headers;
        }
        return null;
    }

    public synchronized void clear() {
        SharedPreferences.Editor editor = prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_REFRESH_TOKEN)
                .remove(KEY_EXPIRATION_TIME)
                .remove(KEY_USER_ID)
                .remove(KEY_USERNAME);
        editor.putBoolean(KEY_OS_SSO_OPTED_OUT, true);
        editor.commit();
    }

    public synchronized String getUsernameFromToken() {
        String stored = getUsername();
        if (stored != null && stored.length() > 0) {
            return stored;
        }
        JSONObject payload = decodePayload();
        if (payload == null) {
            return null;
        }
        String[] keys = new String[]{"username", "preferred_username", "name", "email", "sub"};
        for (int i = 0; i < keys.length; i++) {
            String value = payload.optString(keys[i], "");
            if (value.length() > 0) {
                return value;
            }
        }
        return "User";
    }

    public synchronized String getUserIdFromToken() {
        String stored = getUserId();
        if (stored != null && stored.length() > 0) {
            return stored;
        }
        JSONObject payload = decodePayload();
        if (payload == null) {
            return null;
        }
        String[] keys = new String[]{"id", "sub", "userId"};
        for (int i = 0; i < keys.length; i++) {
            String value = payload.optString(keys[i], "");
            if (value.length() > 0) {
                return value;
            }
        }
        return null;
    }

    private JSONObject decodePayload() {
        String token = getToken();
        if (token == null) {
            return null;
        }
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                return null;
            }
            byte[] decoded = Base64Url.decode(parts[1]);
            if (decoded == null) {
                return null;
            }
            return new JSONObject(new String(decoded, "UTF-8"));
        } catch (Throwable e) {
            return null;
        }
    }
}
