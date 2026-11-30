package id.neotica.neoverse.legacy.feature.addchat.presenter;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import id.neotica.neoverse.legacy.feature.addchat.contract.AddChatView;
import id.neotica.neoverse.legacy.feature.chat.data.ChatRepository;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class AddChatPresenterTest {

    @Mock Context context;
    @Mock AuthManager authManager;
    @Mock ChatRepository chatRepository;
    @Mock AddChatView view;

    private TestPresenter presenter;

    private static class TestPresenter extends AddChatPresenter {
        ResultCallback<Conversation> callback;
        String target;
        int calls;

        TestPresenter(Context context, AuthManager authManager, ChatRepository repository) {
            super(context, authManager, repository);
        }

        @Override
        void requestCreate(String username, ResultCallback<Conversation> callback) {
            calls++;
            target = username;
            this.callback = callback;
        }
    }

    @Before
    public void setUp() {
        when(authManager.isLoggedIn()).thenReturn(true);
        presenter = new TestPresenter(context, authManager, chatRepository);
        presenter.attach(view);
    }

    @Test
    public void startChat_emptyUsername_showsError() {
        presenter.startChat("   ");
        verify(view).showUsernameError();
        assertEquals(0, presenter.calls);
    }

    @Test
    public void startChat_whenLoggedOut_requiresLogin() {
        when(authManager.isLoggedIn()).thenReturn(false);

        presenter.startChat("jdoe");

        verify(view).showLoginRequired();
        assertEquals(0, presenter.calls);
    }

    @Test
    public void startChat_trimsUsername() {
        presenter.startChat("  jdoe  ");
        assertEquals("jdoe", presenter.target);
    }

    @Test
    public void startChat_success_navigates() {
        presenter.startChat("jdoe");
        Conversation conversation = new Conversation("c1", "u2", "jdoe", null, "", 1L, 2L);

        presenter.callback.onResult(ApiResult.success(conversation));

        verify(view).navigateToChat(conversation);
    }

    @Test
    public void startChat_error_showsMessage() {
        presenter.startChat("jdoe");
        presenter.callback.onResult(ApiResult.<Conversation>error("User not found.", 404));

        verify(view).showMessage("User not found.");
    }

    @Test
    public void startChat_unauthorized_requiresLogin() {
        presenter.startChat("jdoe");
        presenter.callback.onResult(ApiResult.<Conversation>error("expired", 401));

        verify(view).showLoginRequired();
    }
}
