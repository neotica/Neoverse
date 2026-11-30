package id.neotica.neoverse.legacy.feature.auth.login.presenter;

import android.content.Context;

import id.neotica.neoverse.legacy.feature.auth.data.AuthRepository;
import id.neotica.neoverse.legacy.feature.auth.data.AuthSession;
import id.neotica.neoverse.legacy.feature.auth.login.contract.LoginView;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.AsyncCall;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

/**
 * MVP presenter owning the login flow.
 */
public class LoginPresenter {

    private final Context context;
    private final AuthRepository authRepository;
    private final AuthManager authManager;

    private LoginView view;

    public LoginPresenter(Context context, AuthRepository authRepository,
                          AuthManager authManager) {
        this.context = context;
        this.authRepository = authRepository;
        this.authManager = authManager;
    }

    public void attach(LoginView view) {
        this.view = view;
    }

    public void detach() {
        this.view = null;
    }

    public void login(String username, String password) {
        if (username == null || username.length() == 0) {
            if (view != null) {
                view.showUsernameError();
            }
            return;
        }
        if (password == null || password.length() == 0) {
            if (view != null) {
                view.showPasswordError();
            }
            return;
        }

        requestLogin(username, password, new ResultCallback<AuthSession>() {
            @Override
            public void onResult(ApiResult<AuthSession> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess() && result.data != null) {
                    AuthSession session = result.data;
                    authManager.saveSession(
                            session.token,
                            session.refreshToken,
                            session.expirationTime,
                            session.userId,
                            session.username
                    );
                    view.navigateToMain();
                    return;
                }
                view.showMessage(result.errorMessage == null
                        ? "Login failed"
                        : result.errorMessage);
            }
        });
    }

    // --- I/O seam: overridden in tests to run synchronously ---

    void requestLogin(final String username, final String password,
                      ResultCallback<AuthSession> callback) {
        new AsyncCall<AuthSession>(context, "Signing in...",
                new AsyncCall.Work<AuthSession>() {
                    @Override
                    public ApiResult<AuthSession> run() {
                        return authRepository.login(username, password);
                    }
                }, callback).execute();
    }
}
