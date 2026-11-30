package id.neotica.neoverse.legacy.feature.auth.data;

import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.utils.AuthManager;

/**
 * Single-flight token refresh shared by REST and WebSocket calls.
 */
public class SessionManager {

    private final AuthManager authManager;
    private final AuthRepository authRepository;

    public SessionManager(AuthManager authManager, AuthRepository authRepository) {
        this.authManager = authManager;
        this.authRepository = authRepository;
    }

    public synchronized String getValidAccessToken() {
        String token = authManager.getToken();
        if (token == null || token.length() == 0) {
            return null;
        }
        if (!authManager.isExpired()) {
            return token;
        }
        return refreshAccessToken();
    }

    public synchronized String refreshAccessToken() {
        String current = authManager.getToken();
        if (current != null && current.length() > 0 && !authManager.isExpired()) {
            return current;
        }
        return refreshAccessTokenInternal();
    }

    /**
     * Refreshes even if the local expiry still looks valid, e.g. after a 401/4401.
     */
    public synchronized String forceRefreshAccessToken() {
        return refreshAccessTokenInternal();
    }

    private String refreshAccessTokenInternal() {
        String refreshToken = authManager.getRefreshToken();
        if (refreshToken == null || refreshToken.length() == 0) {
            authManager.clear();
            return null;
        }

        ApiResult<AuthSession> result = authRepository.refresh(refreshToken);
        if (result.isSuccess() && result.data != null) {
            authManager.saveTokens(
                    result.data.token,
                    result.data.refreshToken,
                    result.data.expirationTime
            );
            return result.data.token;
        }

        if (result.statusCode == 401) {
            authManager.clear();
        }
        return null;
    }

    public boolean isLoggedIn() {
        return authManager.isLoggedIn();
    }

    public synchronized void clearSession() {
        authManager.clear();
    }
}
