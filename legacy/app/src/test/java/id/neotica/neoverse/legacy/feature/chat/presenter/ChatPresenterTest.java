package id.neotica.neoverse.legacy.feature.chat.presenter;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import id.neotica.neoverse.legacy.feature.chat.contract.ChatView;
import id.neotica.neoverse.legacy.feature.chat.data.ChatRepository;
import id.neotica.neoverse.legacy.feature.chat.data.RealtimeClient;
import id.neotica.neoverse.legacy.model.ChatMessage;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.ResultCallback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.anyList;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

@RunWith(MockitoJUnitRunner.class)
public class ChatPresenterTest {

    @Mock Context context;
    @Mock ChatRepository chatRepository;
    @Mock ChatView view;

    private FakeRealtimeClient realtime;
    private TestPresenter presenter;

    private static class FakeRealtimeClient implements RealtimeClient {
        Listener listener;
        boolean connected;
        int connectCalls;
        int disconnectCalls;

        @Override
        public void connect(Listener listener) {
            this.listener = listener;
            connected = true;
            connectCalls++;
        }

        @Override
        public void disconnect() {
            connected = false;
            disconnectCalls++;
        }

        @Override
        public boolean isConnected() {
            return connected;
        }
    }

    private static class TestPresenter extends ChatPresenter {
        ResultCallback<List<ChatMessage>> loadCallback;
        ResultCallback<ChatMessage> sendCallback;
        ResultCallback<Void> deleteCallback;
        String lastAfter;
        String lastSentBody;
        boolean lastShowLoading;
        int loadCalls;

        TestPresenter(Context context, ChatRepository repository, RealtimeClient realtime,
                      String conversationId, String currentUserId) {
            super(context, repository, realtime, conversationId, currentUserId);
        }

        @Override
        void loadMessages(String after, boolean showLoading,
                          ResultCallback<List<ChatMessage>> callback) {
            loadCalls++;
            lastAfter = after;
            lastShowLoading = showLoading;
            loadCallback = callback;
        }

        @Override
        void requestSend(String clientMessageId, String body,
                         ResultCallback<ChatMessage> callback) {
            lastSentBody = body;
            sendCallback = callback;
        }

        @Override
        void requestDelete(ResultCallback<Void> callback) {
            deleteCallback = callback;
        }
    }

    @Before
    public void setUp() {
        realtime = new FakeRealtimeClient();
        presenter = new TestPresenter(context, chatRepository, realtime, "c1", "me");
        presenter.attach(view);
    }

    @Test
    public void resume_loadsInitialMessages() {
        presenter.resume();

        assertEquals(1, presenter.loadCalls);
        assertEquals(null, presenter.lastAfter);
        assertTrue(presenter.lastShowLoading);
        assertEquals(1, realtime.connectCalls);

        ChatMessage message = new ChatMessage("m1", "c1", "u2", "hello", 1L);
        presenter.loadCallback.onResult(ApiResult.success(
                Collections.singletonList(message)));

        verify(view).showEmpty(false);
        verify(view, atLeastOnce()).renderMessages(anyList(), eq("me"));
    }

    @Test
    public void initialLoadEmpty_showsEmptyState() {
        presenter.resume();
        presenter.loadCallback.onResult(ApiResult.<List<ChatMessage>>success(
                new ArrayList<ChatMessage>()));

        verify(view).showEmpty(true);
    }

    @Test
    public void initialLoadUnauthorized_requiresLoginAndDisconnects() {
        presenter.resume();
        presenter.loadCallback.onResult(
                ApiResult.<List<ChatMessage>>error("expired", 401));

        verify(view).showLoginRequired();
        assertTrue(realtime.disconnectCalls > 0);
    }

    @Test
    public void sendMessage_trimsAndRendersReturnedMessage() {
        presenter.resume();
        presenter.loadCallback.onResult(ApiResult.<List<ChatMessage>>success(new ArrayList<ChatMessage>()));

        presenter.sendMessage("  hello  ");

        assertEquals("hello", presenter.lastSentBody);
        verify(view).setSending(true);

        ChatMessage sent = new ChatMessage("m1", "c1", "me", "hello", 2L);
        presenter.sendCallback.onResult(ApiResult.success(sent));

        verify(view).setSending(false);
        verify(view).clearComposer();
        assertRenderedContains("m1");
    }

    @Test
    public void sendMessageError_showsMessage() {
        presenter.resume();
        presenter.loadCallback.onResult(ApiResult.<List<ChatMessage>>success(new ArrayList<ChatMessage>()));

        presenter.sendMessage("hello");
        presenter.sendCallback.onResult(ApiResult.<ChatMessage>error("Unable to send"));

        verify(view).setSending(false);
        verify(view).showMessage("Unable to send");
    }

    @Test
    public void realtimeMessage_isMergedAndDeduplicated() {
        presenter.resume();
        presenter.loadCallback.onResult(ApiResult.<List<ChatMessage>>success(new ArrayList<ChatMessage>()));

        ChatMessage message = new ChatMessage("m1", "c1", "u2", "hello", 1L);
        realtime.listener.onMessage(message);
        realtime.listener.onMessage(message);

        assertEquals(1, lastRendered().size());
    }

    @Test
    public void realtimeMessage_forOtherConversationIsIgnored() {
        presenter.resume();
        presenter.loadCallback.onResult(ApiResult.<List<ChatMessage>>success(new ArrayList<ChatMessage>()));

        realtime.listener.onMessage(
                new ChatMessage("m1", "other", "u2", "hello", 1L));

        assertEquals(0, lastRendered().size());
    }

    @Test
    public void connected_backfillsAfterLatestMessage() {
        presenter.resume();
        presenter.loadCallback.onResult(ApiResult.<List<ChatMessage>>success(new ArrayList<ChatMessage>()));

        realtime.listener.onConnected();

        assertEquals(2, presenter.loadCalls);

        ChatMessage message = new ChatMessage("m1", "c1", "u2", "hello", 1L);
        presenter.loadCallback.onResult(ApiResult.success(
                Collections.singletonList(message)));

        assertRenderedContains("m1");
    }

    @Test
    public void authFailure_requiresLogin() {
        realtime.listener = null;
        presenter.resume();

        realtime.listener.onAuthFailure();

        verify(view).showLoginRequired();
    }

    @Test
    public void deleteConversation_success_navigatesBack() {
        presenter.resume();
        presenter.loadCallback.onResult(ApiResult.<List<ChatMessage>>success(new ArrayList<ChatMessage>()));

        presenter.deleteConversation();
        presenter.deleteCallback.onResult(ApiResult.<Void>success(null));

        verify(view).navigateBack();
        assertTrue(realtime.disconnectCalls > 0);
    }

    @Test
    public void pause_disconnectsRealtime() {
        presenter.resume();
        presenter.pause();

        assertTrue(realtime.disconnectCalls > 0);
    }

    @SuppressWarnings("unchecked")
    private List<ChatMessage> lastRendered() {
        ArgumentCaptor<List<ChatMessage>> captor =
                (ArgumentCaptor) ArgumentCaptor.forClass(List.class);
        verify(view, atLeastOnce()).renderMessages(captor.capture(), eq("me"));
        return captor.getValue();
    }

    private void assertRenderedContains(String id) {
        List<ChatMessage> rendered = lastRendered();
        boolean found = false;
        for (int i = 0; i < rendered.size(); i++) {
            if (id.equals(rendered.get(i).id)) {
                found = true;
            }
        }
        assertTrue(found);
    }
}
