package id.neotica.neoverse.legacy.feature.auth.forgotpassword.presenter;

import android.content.Context;

import id.neotica.neoverse.legacy.feature.auth.data.AuthRepository;
import id.neotica.neoverse.legacy.feature.auth.forgotpassword.contract.ForgotPasswordView;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.AsyncCall;
import id.neotica.neoverse.legacy.network.ResultCallback;

/**
 * MVP presenter owning the forgot-password flow.
 */
public class ForgotPasswordPresenter {

    private final Context context;
    private final AuthRepository authRepository;

    private ForgotPasswordView view;

    public ForgotPasswordPresenter(Context context, AuthRepository authRepository) {
        this.context = context;
        this.authRepository = authRepository;
    }

    public void attach(ForgotPasswordView view) {
        this.view = view;
    }

    public void detach() {
        this.view = null;
    }

    public void sendResetLink(String email) {
        if (email == null || email.length() == 0) {
            if (view != null) {
                view.showEmailError();
            }
            return;
        }

        requestForgot(email, new ResultCallback<String>() {
            @Override
            public void onResult(ApiResult<String> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess()) {
                    view.showMessage(result.data == null
                            ? "If the email exists, a reset link has been sent."
                            : result.data);
                    view.finishScreen();
                    return;
                }
                view.showMessage(result.errorMessage == null
                        ? "Request failed"
                        : result.errorMessage);
            }
        });
    }

    // --- I/O seam: overridden in tests to run synchronously ---

    void requestForgot(final String email, ResultCallback<String> callback) {
        new AsyncCall<String>(context, "Sending...",
                new AsyncCall.Work<String>() {
                    @Override
                    public ApiResult<String> run() {
                        return authRepository.forgotPassword(email);
                    }
                }, callback).execute();
    }
}
