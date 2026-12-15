package id.neotica.neoverse.legacy.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

public final class NeoticaOsAccountSync {

    private static final String SESSION_URI = "content://id.neotica.setup.account/session";
    private static final String COLUMN_SIGNED_IN = "signed_in";
    private static final String COLUMN_USERNAME = "username";
    private static final String COLUMN_TOKEN = "token";
    private static final String COLUMN_REFRESH_TOKEN = "refresh_token";
    private static final String COLUMN_EXPIRATION_TIME = "expiration_time";

    private NeoticaOsAccountSync() {
    }

    public static boolean bootstrapIfNeeded(Context context) {
        if (context == null) {
            return false;
        }
        return bootstrapIfNeeded(context.getContentResolver(), new AuthManager(context));
    }

    static boolean bootstrapIfNeeded(ContentResolver contentResolver, AuthManager authManager) {
        if (contentResolver == null || authManager == null) {
            return false;
        }
        if (authManager.isLoggedIn() || authManager.isOsSsoOptedOut()) {
            return false;
        }

        Cursor cursor = null;
        try {
            cursor = contentResolver.query(Uri.parse(SESSION_URI), null, null, null, null);
            if (cursor == null || !cursor.moveToFirst()) {
                return false;
            }

            int signedInIndex = cursor.getColumnIndex(COLUMN_SIGNED_IN);
            if (signedInIndex < 0 || cursor.getInt(signedInIndex) != 1) {
                return false;
            }

            int tokenIndex = cursor.getColumnIndex(COLUMN_TOKEN);
            if (tokenIndex < 0 || cursor.isNull(tokenIndex)) {
                return false;
            }
            String token = cursor.getString(tokenIndex);
            if (token == null || token.length() == 0) {
                return false;
            }

            int refreshTokenIndex = cursor.getColumnIndex(COLUMN_REFRESH_TOKEN);
            String refreshToken = (refreshTokenIndex >= 0 && !cursor.isNull(refreshTokenIndex))
                    ? cursor.getString(refreshTokenIndex)
                    : "";
            if (refreshToken == null) {
                refreshToken = "";
            }

            int expirationIndex = cursor.getColumnIndex(COLUMN_EXPIRATION_TIME);
            long expirationTime = (expirationIndex >= 0 && !cursor.isNull(expirationIndex))
                    ? cursor.getLong(expirationIndex)
                    : 0L;

            int usernameIndex = cursor.getColumnIndex(COLUMN_USERNAME);
            String username = (usernameIndex >= 0 && !cursor.isNull(usernameIndex))
                    ? cursor.getString(usernameIndex)
                    : null;
            if (username != null) {
                username = username.trim();
            }

            authManager.saveTokens(token, refreshToken, expirationTime);
            String userId = authManager.getUserIdFromToken();
            if (username == null || username.length() == 0) {
                username = authManager.getUsernameFromToken();
            }
            if (username != null) {
                username = username.trim();
            }
            authManager.saveUserInfo(userId != null ? userId : "", username != null ? username : "");
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (cursor != null) {
                try {
                    cursor.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
