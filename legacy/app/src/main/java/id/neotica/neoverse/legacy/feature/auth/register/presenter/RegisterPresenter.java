package id.neotica.neoverse.legacy.feature.auth.register.presenter;

import android.content.Context;

import id.neotica.neoverse.legacy.feature.auth.data.AuthRepository;
import id.neotica.neoverse.legacy.feature.auth.register.contract.RegisterView;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.AsyncCall;
import id.neotica.neoverse.legacy.network.ResultCallback;

/**
 * MVP presenter owning the registration flow.
 */
public class RegisterPresenter {

    private final Context context;
    private final AuthRepository authRepository;

    private RegisterView view;

    public RegisterPresenter(Context context, AuthRepository authRepository) {
        this.context = context;
        this.authRepository = authRepository;
    }

    public void attach(RegisterView view) {
        this.view = view;
    }

    public void detach() {
        this.view = null;
    }

    public void register(String username, String email, String password) {
        if (username == null || username.length() == 0) {
            if (view != null) {
                view.showUsernameError();
            }
            return;
        }
        if (email == null || email.length() == 0) {
            if (view != null) {
                view.showEmailError();
            }
            return;
        }
        if (password == null || password.length() == 0) {
            if (view != null) {
                view.showPasswordError();
            }
            return;
        }

        requestRegister(username, email, password, new ResultCallback<String>() {
            @Override
            public void onResult(ApiResult<String> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess()) {
                    view.showMessage(result.data == null ? "Account created." : result.data);
                    view.finishScreen();
                    return;
                }
                view.showMessage(result.errorMessage == null
                        ? "Registration failed"
                        : result.errorMessage);
            }
        });
    }

    // --- I/O seam: overridden in tests to run synchronously ---

    void requestRegister(final String username, final String email, final String password,
                         ResultCallback<String> callback) {
        new AsyncCall<String>(context, "Registering...",
                new AsyncCall.Work<String>() {
                    @Override
                    public ApiResult<String> run() {
                        return authRepository.register(username, email, password);
                    }
                }, callback).execute();
    }
}
