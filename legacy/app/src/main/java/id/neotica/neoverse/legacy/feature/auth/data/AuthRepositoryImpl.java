package id.neotica.neoverse.legacy.feature.auth.data;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

import id.neotica.neoverse.legacy.BuildConfig;
import id.neotica.neoverse.legacy.network.ApiErrors;
import id.neotica.neoverse.legacy.network.ApiHttpClient;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.RawHttpResponse;

public class AuthRepositoryImpl implements AuthRepository {

    private final ApiHttpClient http;

    public AuthRepositoryImpl(ApiHttpClient http) {
        this.http = http;
    }

    @Override
    public ApiResult<AuthSession> login(String username, String password) {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Username", username);
        headers.put("Password", password);

        RawHttpResponse response = http.request(
                "GET", BuildConfig.AUTH_BASE_URL + "/auth/login", null, headers);

        if (response.statusCode == 200) {
            AuthSession session = parseSession(response.body);
            if (session == null) {
                return ApiResult.error("Unable to parse login response", 200);
            }

            RawHttpResponse idResponse = http.request(
                    "GET", BuildConfig.AUTH_BASE_URL + "/auth/user/userid", null,
                    bearer(session.token));
            RawHttpResponse nameResponse = http.request(
                    "GET", BuildConfig.AUTH_BASE_URL + "/auth/user/username", null,
                    bearer(session.token));

            String userId = trimBody(idResponse);
            String resolvedName = trimBody(nameResponse);
            if (idResponse.statusCode == 200 && nameResponse.statusCode == 200
                    && userId.length() > 0 && resolvedName.length() > 0) {
                return ApiResult.success(session.withUserInfo(userId, resolvedName), 200);
            }
            return ApiResult.error("Unable to load account details", 0);
        }

        if (response.statusCode == 401) {
            return ApiResult.error("Invalid username or password", 401);
        }
        if (response.statusCode == 403) {
            return ApiResult.error("Email not verified. Check your email.", 403);
        }
        if (response.statusCode == 429) {
            return ApiResult.error("Too many attempts. Try again later.", 429);
        }
        return ApiResult.error(ApiErrors.message(response, "Login failed"), response.statusCode);
    }

    @Override
    public ApiResult<AuthSession> refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.length() == 0) {
            return ApiResult.error("Session expired. Please sign in again.", 401);
        }
        RawHttpResponse response = http.request(
                "GET", BuildConfig.AUTH_BASE_URL + "/auth/reload", null, bearer(refreshToken));

        if (response.statusCode == 200) {
            AuthSession session = parseSession(response.body);
            if (session == null) {
                return ApiResult.error("Unable to parse session response", 200);
            }
            return ApiResult.success(session, 200);
        }
        if (response.statusCode == 401) {
            return ApiResult.error("Session expired. Please sign in again.", 401);
        }
        return ApiResult.error(ApiErrors.message(response, "Unable to refresh session"),
                response.statusCode);
    }

    @Override
    public ApiResult<String> register(String username, String email, String password) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("username", username);
            payload.put("email", email);
            payload.put("password", password);

            RawHttpResponse response = http.request(
                    "POST", BuildConfig.AUTH_BASE_URL + "/auth/register",
                    payload.toString(), null);
            if (response.statusCode == 200) {
                return ApiResult.success(parseMessage(response.body,
                        "Account created. Check your email for verification."), 200);
            }
            return ApiResult.error(ApiErrors.message(response, "Registration failed"),
                    response.statusCode);
        } catch (Exception e) {
            return ApiResult.error("Unable to create request");
        }
    }

    @Override
    public ApiResult<String> forgotPassword(String email) {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Email", email);

        RawHttpResponse response = http.request(
                "POST", BuildConfig.AUTH_BASE_URL + "/auth/forgot-password", null, headers);
        if (response.statusCode == 200) {
            return ApiResult.success(parseMessage(response.body,
                    "If the email exists, a reset link has been sent."), 200);
        }
        return ApiResult.error(ApiErrors.message(response, "Unable to send reset link"),
                response.statusCode);
    }

    @Override
    public ApiResult<String> resendVerification(String email) {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Email", email);

        RawHttpResponse response = http.request(
                "POST", BuildConfig.AUTH_BASE_URL + "/auth/resend-verification", null, headers);
        if (response.statusCode == 200) {
            return ApiResult.success("Verification email sent", 200);
        }
        return ApiResult.error(ApiErrors.message(response, "Unable to resend verification"),
                response.statusCode);
    }

    private AuthSession parseSession(String body) {
        try {
            return AuthSession.fromJson(new JSONObject(body));
        } catch (Exception e) {
            return null;
        }
    }

    private String parseMessage(String body, String fallback) {
        try {
            String message = new JSONObject(body).optString("message", "");
            if (message.length() > 0) {
                return message;
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private String trimBody(RawHttpResponse response) {
        if (response.body == null) {
            return "";
        }
        return response.body.trim();
    }

    private Map<String, String> bearer(String token) {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Authorization", "Bearer " + token);
        return headers;
    }
}
