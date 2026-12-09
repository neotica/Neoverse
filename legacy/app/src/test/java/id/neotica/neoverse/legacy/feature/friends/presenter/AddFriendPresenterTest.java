package id.neotica.neoverse.legacy.feature.friends.presenter;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import id.neotica.neoverse.legacy.feature.friends.contract.AddFriendView;
import id.neotica.neoverse.legacy.feature.friends.data.FriendRepository;
import id.neotica.neoverse.legacy.model.FriendRequest;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class AddFriendPresenterTest {

    @Mock Context context;
    @Mock AuthManager authManager;
    @Mock FriendRepository friendRepository;
    @Mock AddFriendView view;

    private TestPresenter presenter;

    private static class TestPresenter extends AddFriendPresenter {
        ResultCallback<FriendRequest> callback;
        String username;
        int calls;

        TestPresenter(Context context, AuthManager authManager, FriendRepository repository) {
            super(context, authManager, repository);
        }

        @Override
        void requestSend(String username, ResultCallback<FriendRequest> callback) {
            calls++;
            this.username = username;
            this.callback = callback;
        }
    }

    @Before
    public void setUp() {
        when(authManager.isLoggedIn()).thenReturn(true);
        presenter = new TestPresenter(context, authManager, friendRepository);
        presenter.attach(view);
    }

    @Test
    public void sendRequest_emptyUsername_showsError() {
        presenter.sendRequest("  ");

        verify(view).showUsernameError();
        assertEquals(0, presenter.calls);
    }

    @Test
    public void sendRequest_whenLoggedOut_requiresLogin() {
        when(authManager.isLoggedIn()).thenReturn(false);

        presenter.sendRequest("alex");

        verify(view).showLoginRequired();
        assertEquals(0, presenter.calls);
    }

    @Test
    public void sendRequest_trimsAndFinishesOnSuccess() {
        presenter.sendRequest("  alex  ");
        assertEquals("alex", presenter.username);

        presenter.callback.onResult(ApiResult.success(
                new FriendRequest("r1", "u2", "alex", null, false, 1L)));

        verify(view).showMessage("Friend request sent.");
        verify(view).finishScreen();
    }

    @Test
    public void sendRequest_error_showsMessage() {
        presenter.sendRequest("alex");
        presenter.callback.onResult(
                ApiResult.<FriendRequest>error("You are already friends."));

        verify(view).showMessage("You are already friends.");
    }
}
