package id.neotica.neoverse.legacy.feature.auth.login.presenter;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import id.neotica.neoverse.legacy.feature.auth.data.AuthRepository;
import id.neotica.neoverse.legacy.feature.auth.data.AuthSession;
import id.neotica.neoverse.legacy.feature.auth.login.contract.LoginView;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@RunWith(MockitoJUnitRunner.class)
public class LoginPresenterTest {

    @Mock Context context;
    @Mock AuthRepository authRepository;
    @Mock AuthManager authManager;
    @Mock LoginView view;

    private TestPresenter presenter;

    private static class TestPresenter extends LoginPresenter {
        ResultCallback<AuthSession> callback;
        int calls;
        String lastUsername;
        String lastPassword;

        TestPresenter(Context context, AuthRepository repository, AuthManager manager) {
            super(context, repository, manager);
        }

        @Override
        void requestLogin(String username, String password,
                          ResultCallback<AuthSession> callback) {
            calls++;
            lastUsername = username;
            lastPassword = password;
            this.callback = callback;
        }
    }

    @Before
    public void setUp() {
        presenter = new TestPresenter(context, authRepository, authManager);
        presenter.attach(view);
    }

    @Test
    public void login_emptyUsername_showsError() {
        presenter.login("", "pw");

        verify(view).showUsernameError();
        assertEquals(0, presenter.calls);
    }

    @Test
    public void login_emptyPassword_showsError() {
        presenter.login("user", "");

        verify(view).showPasswordError();
        assertEquals(0, presenter.calls);
    }

    @Test
    public void login_success_savesSessionAndNavigates() {
        presenter.login("user", "pw");
        assertEquals("user", presenter.lastUsername);
        assertEquals("pw", presenter.lastPassword);

        presenter.callback.onResult(ApiResult.success(
                new AuthSession("jwt", "refresh", 123L, "user-1", "john")));

        verify(authManager).saveSession("jwt", "refresh", 123L, "user-1", "john");
        verify(view).navigateToMain();
    }

    @Test
    public void login_error_showsMessage() {
        presenter.login("user", "pw");
        presenter.callback.onResult(ApiResult.<AuthSession>error("Invalid credentials", 401));

        verify(view).showMessage("Invalid credentials");
    }

    @Test
    public void detach_ignoresLateCallback() {
        presenter.login("user", "pw");
        presenter.detach();
        reset(view);

        presenter.callback.onResult(ApiResult.success(
                new AuthSession("jwt", "refresh", 123L, "user-1", "john")));

        verifyNoMoreInteractions(view);
    }
}
