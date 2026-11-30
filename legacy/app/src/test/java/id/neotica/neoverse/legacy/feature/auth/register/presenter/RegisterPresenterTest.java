package id.neotica.neoverse.legacy.feature.auth.register.presenter;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import id.neotica.neoverse.legacy.feature.auth.data.AuthRepository;
import id.neotica.neoverse.legacy.feature.auth.register.contract.RegisterView;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.ResultCallback;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;

@RunWith(MockitoJUnitRunner.class)
public class RegisterPresenterTest {

    @Mock Context context;
    @Mock AuthRepository authRepository;
    @Mock RegisterView view;

    private TestPresenter presenter;

    private static class TestPresenter extends RegisterPresenter {
        ResultCallback<String> callback;
        int calls;
        String username;
        String email;

        TestPresenter(Context context, AuthRepository repository) {
            super(context, repository);
        }

        @Override
        void requestRegister(String username, String email, String password,
                             ResultCallback<String> callback) {
            calls++;
            this.username = username;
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
    public void register_validatesFields() {
        presenter.register("", "a@b.c", "pw");
        verify(view).showUsernameError();

        presenter.register("user", "", "pw");
        verify(view).showEmailError();

        presenter.register("user", "a@b.c", "");
        verify(view).showPasswordError();

        assertEquals(0, presenter.calls);
    }

    @Test
    public void register_success_showsMessageAndFinishes() {
        presenter.register("user", "a@b.c", "pw");

        assertEquals("user", presenter.username);
        assertEquals("a@b.c", presenter.email);
        presenter.callback.onResult(ApiResult.success("Check your email"));

        verify(view).showMessage("Check your email");
        verify(view).finishScreen();
    }

    @Test
    public void register_error_showsMessage() {
        presenter.register("user", "a@b.c", "pw");
        presenter.callback.onResult(ApiResult.<String>error("Username is already taken.", 409));

        verify(view).showMessage("Username is already taken.");
    }
}
