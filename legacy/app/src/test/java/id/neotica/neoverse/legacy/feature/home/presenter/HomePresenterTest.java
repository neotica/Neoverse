package id.neotica.neoverse.legacy.feature.home.presenter;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import java.util.ArrayList;
import java.util.List;

import id.neotica.neoverse.legacy.feature.chat.data.ChatRepository;
import id.neotica.neoverse.legacy.feature.home.contract.HomeView;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class HomePresenterTest {

    @Mock Context context;
    @Mock AuthManager authManager;
    @Mock ChatRepository chatRepository;
    @Mock HomeView view;

    private TestPresenter presenter;

    private static class TestPresenter extends HomePresenter {
        ResultCallback<List<Conversation>> callback;
        int calls;

        TestPresenter(Context context, AuthManager authManager, ChatRepository repository) {
            super(context, authManager, repository);
        }

        @Override
        void requestConversations(ResultCallback<List<Conversation>> callback) {
            calls++;
            this.callback = callback;
        }
    }

    @Before
    public void setUp() {
        presenter = new TestPresenter(context, authManager, chatRepository);
        presenter.attach(view);
    }

    @Test
    public void load_whenLoggedOut_requiresLogin() {
        when(authManager.isLoggedIn()).thenReturn(false);

        presenter.load();

        verify(view).showLoginRequired();
        assertEquals(0, presenter.calls);
    }

    @Test
    public void load_success_rendersConversations() {
        when(authManager.isLoggedIn()).thenReturn(true);
        presenter.load();

        List<Conversation> conversations = new ArrayList<Conversation>();
        conversations.add(new Conversation("c1", "u2", "jdoe", null, "hi", 1L, 2L));
        presenter.callback.onResult(ApiResult.success(conversations));

        verify(view).renderConversations(conversations);
        verify(view).showEmpty(false);
    }

    @Test
    public void load_empty_showsEmptyState() {
        when(authManager.isLoggedIn()).thenReturn(true);
        presenter.load();

        presenter.callback.onResult(ApiResult.<List<Conversation>>success(new ArrayList<Conversation>()));

        verify(view).showEmpty(true);
    }

    @Test
    public void load_error_showsMessage() {
        when(authManager.isLoggedIn()).thenReturn(true);
        presenter.load();

        presenter.callback.onResult(ApiResult.<List<Conversation>>error("boom"));

        verify(view).showError("boom");
    }

    @Test
    public void load_unauthorized_requiresLogin() {
        when(authManager.isLoggedIn()).thenReturn(true);
        presenter.load();

        presenter.callback.onResult(ApiResult.<List<Conversation>>error("expired", 401));

        verify(view).showLoginRequired();
    }

    @Test
    public void load_whileLoading_doesNotStartAnotherRequest() {
        when(authManager.isLoggedIn()).thenReturn(true);

        presenter.load();
        presenter.load();

        assertEquals(1, presenter.calls);
    }
}
