package id.neotica.neoverse.legacy.feature.friends.presenter;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import java.util.Collections;

import id.neotica.neoverse.legacy.feature.chat.data.ChatRepository;
import id.neotica.neoverse.legacy.feature.friends.contract.FriendsView;
import id.neotica.neoverse.legacy.feature.friends.data.FriendRepository;
import id.neotica.neoverse.legacy.feature.friends.domain.FriendsData;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.model.Friend;
import id.neotica.neoverse.legacy.model.FriendRequest;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class FriendsPresenterTest {

    @Mock Context context;
    @Mock AuthManager authManager;
    @Mock FriendRepository friendRepository;
    @Mock ChatRepository chatRepository;
    @Mock FriendsView view;

    private TestPresenter presenter;

    private static class TestPresenter extends FriendsPresenter {
        ResultCallback<FriendsData> loadCallback;
        ResultCallback<Friend> acceptCallback;
        ResultCallback<Void> declineCallback;
        ResultCallback<Void> unfriendCallback;
        ResultCallback<Conversation> chatCallback;
        boolean lastShowLoading;
        int loadCalls;

        TestPresenter(Context context, AuthManager authManager, FriendRepository friends,
                      ChatRepository chat) {
            super(context, authManager, friends, chat);
        }

        @Override
        void requestLoad(boolean showLoading, ResultCallback<FriendsData> callback) {
            loadCalls++;
            lastShowLoading = showLoading;
            loadCallback = callback;
        }

        @Override
        void requestAccept(String requestId, ResultCallback<Friend> callback) {
            acceptCallback = callback;
        }

        @Override
        void requestDeclineOrCancel(String requestId, ResultCallback<Void> callback) {
            declineCallback = callback;
        }

        @Override
        void requestUnfriend(String userId, ResultCallback<Void> callback) {
            unfriendCallback = callback;
        }

        @Override
        void requestStartChat(String username, ResultCallback<Conversation> callback) {
            chatCallback = callback;
        }
    }

    @Before
    public void setUp() {
        when(authManager.isLoggedIn()).thenReturn(true);
        presenter = new TestPresenter(context, authManager, friendRepository, chatRepository);
        presenter.attach(view);
    }

    @Test
    public void load_whenLoggedOut_requiresLogin() {
        when(authManager.isLoggedIn()).thenReturn(false);

        presenter.load();

        verify(view).showLoginRequired();
        assertEquals(0, presenter.loadCalls);
    }

    @Test
    public void load_success_rendersData() {
        presenter.load();

        FriendsData data = new FriendsData(
                Collections.singletonList(
                        new FriendRequest("r1", "u2", "alex", null, true, 1L)),
                Collections.singletonList(new Friend("u2", "alex", null, 2L)));

        presenter.loadCallback.onResult(ApiResult.success(data));

        verify(view).render(data);
        verify(view).showEmpty(false);
        assertEquals(true, presenter.lastShowLoading);
    }

    @Test
    public void load_error_showsError() {
        presenter.load();

        presenter.loadCallback.onResult(
                ApiResult.<FriendsData>error("Unable to load friends"));

        verify(view).showError("Unable to load friends");
    }

    @Test
    public void accept_success_reloads() {
        FriendRequest request = new FriendRequest("r1", "u2", "alex", null, true, 1L);
        presenter.acceptRequest(request);

        presenter.acceptCallback.onResult(
                ApiResult.success(new Friend("u2", "alex", null, 2L)));

        verify(view).showMessage("Friend added.");
        assertEquals(1, presenter.loadCalls);
        assertEquals(false, presenter.lastShowLoading);
    }

    @Test
    public void startChat_success_opensConversation() {
        Friend friend = new Friend("u2", "alex", null, 2L);
        presenter.startChat(friend);

        Conversation conversation = new Conversation("c1", "u2", "alex", null, "", 1L, 2L);
        presenter.chatCallback.onResult(ApiResult.success(conversation));

        verify(view).openConversation(conversation);
    }
}
