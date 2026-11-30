package id.neotica.neoverse.legacy.feature.auth.data;

import id.neotica.neoverse.legacy.network.ApiResult;

public interface AuthRepository {

    ApiResult<AuthSession> login(String username, String password);

    ApiResult<AuthSession> refresh(String refreshToken);

    ApiResult<String> register(String username, String email, String password);

    ApiResult<String> forgotPassword(String email);

    ApiResult<String> resendVerification(String email);
}
