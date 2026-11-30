package id.neotica.neoverse.legacy.feature.auth.forgotpassword.presenter;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import id.neotica.neoverse.legacy.feature.auth.data.AuthRepository;
import id.neotica.neoverse.legacy.feature.auth.forgotpassword.contract.ForgotPasswordView;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.ResultCallback;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;

@RunWith(MockitoJUnitRunner.class)
public class ForgotPasswordPresenterTest {

    @Mock Context context;
    @Mock AuthRepository authRepository;
    @Mock ForgotPasswordView view;

    private TestPresenter presenter;

    private static class TestPresenter extends ForgotPasswordPresenter {
        ResultCallback<String> callback;
        String email;
        int calls;

        TestPresenter(Context context, AuthRepository repository) {
            super(context, repository);
        }

        @Override
        void requestForgot(String email, ResultCallback<String> callback) {
            calls++;
            this.email = email;
            this.callback = callback;
        }
    }

    @Before
    public void setUp() {
        presenter = new TestPresenter(context, authRepository);
        presenter.attach(view);
    }

    @Test
    public void sendResetLink_emptyEmail_showsError() {
        presenter.sendResetLink("");

        verify(view).showEmailError();
        assertEquals(0, presenter.calls);
    }

    @Test
    public void sendResetLink_success_showsMessageAndFinishes() {
        presenter.sendResetLink("a@b.c");
        assertEquals("a@b.c", presenter.email);

        presenter.callback.onResult(ApiResult.success("Reset link sent"));

        verify(view).showMessage("Reset link sent");
        verify(view).finishScreen();
    }

    @Test
    public void sendResetLink_error_showsMessage() {
        presenter.sendResetLink("a@b.c");
        presenter.callback.onResult(ApiResult.<String>error("Too many requests", 429));

        verify(view).showMessage("Too many requests");
    }
}
