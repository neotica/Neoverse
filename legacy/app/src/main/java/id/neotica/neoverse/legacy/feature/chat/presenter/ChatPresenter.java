package id.neotica.neoverse.legacy.feature.chat.presenter;

import android.content.Context;
import android.os.Handler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import id.neotica.neoverse.legacy.feature.chat.contract.ChatView;
import id.neotica.neoverse.legacy.feature.chat.data.ChatRepository;
import id.neotica.neoverse.legacy.feature.chat.data.RealtimeClient;
import id.neotica.neoverse.legacy.model.ChatMessage;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.AsyncCall;
import id.neotica.neoverse.legacy.network.ResultCallback;

public class ChatPresenter {

    private static final long POLL_INTERVAL_MS = 5000L;
    private static final int MAX_MESSAGE_LENGTH = 4000;

    private final Context context;
    private final ChatRepository chatRepository;
    private final RealtimeClient realtimeClient;
    private final String conversationId;
    private final String currentUserId;
    private final Handler handler = new Handler();
    private final List<ChatMessage> messages = new ArrayList<ChatMessage>();

    private ChatView view;
    private boolean loaded;
    private boolean paused = true;
    private boolean polling;
    private boolean sending;
    private boolean deleting;
    private boolean messageRequestInFlight;
    private boolean backfillPending;
    private String lastError;

    private final RealtimeClient.Listener realtimeListener = new RealtimeClient.Listener() {
        @Override
        public void onMessage(ChatMessage message) {
            if (message != null && conversationId.equals(message.conversationId)) {
                mergeMessages(Collections.singletonList(message), false);
            }
        }

        @Override
        public void onConversationUpdated(Conversation conversation) {
        }

        @Override
        public void onConnected() {
            backfill();
        }

        @Override
        public void onDisconnected() {
        }

        @Override
        public void onAuthFailure() {
            showLoginRequired();
        }
    };

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (!polling || paused) {
                return;
            }
            if (!realtimeClient.isConnected()) {
                backfill();
            }
            handler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    public ChatPresenter(Context context, ChatRepository chatRepository,
                         RealtimeClient realtimeClient, String conversationId,
                         String currentUserId) {
        this.context = context;
        this.chatRepository = chatRepository;
        this.realtimeClient = realtimeClient;
        this.conversationId = conversationId;
        this.currentUserId = currentUserId == null ? "" : currentUserId;
    }

    public void attach(ChatView view) {
        this.view = view;
    }

    public void resume() {
        paused = false;
        if (!loaded) {
            loaded = true;
            requestMessages(null, true, true);
        } else {
            backfill();
        }
        realtimeClient.connect(realtimeListener);
        startPolling();
    }

    public void pause() {
        paused = true;
        stopPolling();
        realtimeClient.disconnect();
    }

    public void detach() {
        pause();
        view = null;
    }

    public void sendMessage(String body) {
        final String trimmed = body == null ? "" : body.trim();
        if (trimmed.length() == 0 || sending) {
            return;
        }
        if (trimmed.length() > MAX_MESSAGE_LENGTH) {
            if (view != null) {
                view.showMessage("Message is too long.");
            }
            return;
        }

        sending = true;
        if (view != null) {
            view.setSending(true);
        }

        final String clientMessageId = UUID.randomUUID().toString();
        requestSend(clientMessageId, trimmed, new ResultCallback<ChatMessage>() {
            @Override
            public void onResult(ApiResult<ChatMessage> result) {
                sending = false;
                if (view != null) {
                    view.setSending(false);
                }
                if (result.isSuccess() && result.data != null) {
                    lastError = null;
                    if (view != null) {
                        view.clearComposer();
                    }
                    mergeMessages(Collections.singletonList(result.data), false);
                    return;
                }
                if (result.isUnauthorized()) {
                    showLoginRequired();
                    return;
                }
                if (view != null) {
                    view.showMessage(result.errorMessage == null
                            ? "Unable to send message"
                            : result.errorMessage);
                }
            }
        });
    }

    public void deleteConversation() {
        if (deleting) {
            return;
        }
        deleting = true;
        requestDelete(new ResultCallback<Void>() {
            @Override
            public void onResult(ApiResult<Void> result) {
                deleting = false;
                if (result.isSuccess()) {
                    realtimeClient.disconnect();
                    if (view != null) {
                        view.navigateBack();
                    }
                    return;
                }
                if (result.isUnauthorized()) {
                    showLoginRequired();
                    return;
                }
                if (view != null) {
                    view.showMessage(result.errorMessage == null
                            ? "Unable to delete chat"
                            : result.errorMessage);
                }
            }
        });
    }

    private void backfill() {
        if (paused) {
            return;
        }
        if (messageRequestInFlight) {
            backfillPending = true;
            return;
        }
        String lastId = lastMessageId();
        requestMessages(lastId, messages.isEmpty(), false);
    }

    private void requestMessages(final String after, final boolean replace,
                                 final boolean showLoading) {
        if (messageRequestInFlight) {
            return;
        }
        messageRequestInFlight = true;
        loadMessages(after, showLoading, new ResultCallback<List<ChatMessage>>() {
            @Override
            public void onResult(ApiResult<List<ChatMessage>> result) {
                messageRequestInFlight = false;
                boolean pending = backfillPending;
                backfillPending = false;
                if (view == null) {
                    return;
                }
                if (result.isSuccess()) {
                    lastError = null;
                    mergeMessages(result.data, replace);
                } else if (result.isUnauthorized()) {
                    showLoginRequired();
                    return;
                } else {
                    String message = result.errorMessage == null
                            ? "Unable to load messages"
                            : result.errorMessage;
                    if (!message.equals(lastError)) {
                        lastError = message;
                        view.showError(message);
                    }
                }
                if (pending) {
                    backfill();
                }
            }
        });
    }

    // --- I/O seams: overridden in tests to run synchronously ---

    void loadMessages(final String after, boolean showLoading,
                      ResultCallback<List<ChatMessage>> callback) {
        new AsyncCall<List<ChatMessage>>(context, showLoading ? "Loading messages..." : null,
                new AsyncCall.Work<List<ChatMessage>>() {
                    @Override
                    public ApiResult<List<ChatMessage>> run() {
                        return chatRepository.getMessages(conversationId, after);
                    }
                }, callback).execute();
    }

    void requestSend(final String clientMessageId, final String body,
                     ResultCallback<ChatMessage> callback) {
        new AsyncCall<ChatMessage>(context, null, new AsyncCall.Work<ChatMessage>() {
            @Override
            public ApiResult<ChatMessage> run() {
                return chatRepository.sendMessage(conversationId, clientMessageId, body);
            }
        }, callback).execute();
    }

    void requestDelete(ResultCallback<Void> callback) {
        new AsyncCall<Void>(context, "Deleting...", new AsyncCall.Work<Void>() {
            @Override
            public ApiResult<Void> run() {
                return chatRepository.deleteConversation(conversationId);
            }
        }, callback).execute();
    }

    private void mergeMessages(List<ChatMessage> incoming, boolean replace) {
        List<ChatMessage> preserved = null;
        if (replace) {
            preserved = new ArrayList<ChatMessage>(messages);
            messages.clear();
        }
        if (incoming != null) {
            for (int i = 0; i < incoming.size(); i++) {
                ChatMessage message = incoming.get(i);
                if (message != null && !messages.contains(message)) {
                    messages.add(message);
                }
            }
        }
        if (preserved != null) {
            for (int i = 0; i < preserved.size(); i++) {
                ChatMessage message = preserved.get(i);
                if (!messages.contains(message)) {
                    messages.add(message);
                }
            }
        }
        Collections.sort(messages, new Comparator<ChatMessage>() {
            @Override
            public int compare(ChatMessage left, ChatMessage right) {
                if (left.createdAt == right.createdAt) {
                    return 0;
                }
                return left.createdAt < right.createdAt ? -1 : 1;
            }
        });
        if (view != null) {
            view.renderMessages(new ArrayList<ChatMessage>(messages), currentUserId);
            view.showEmpty(messages.isEmpty());
        }
    }

    private String lastMessageId() {
        if (messages.isEmpty()) {
            return null;
        }
        return messages.get(messages.size() - 1).id;
    }

    private void startPolling() {
        if (polling) {
            return;
        }
        polling = true;
        handler.postDelayed(pollTask, POLL_INTERVAL_MS);
    }

    private void stopPolling() {
        polling = false;
        handler.removeCallbacks(pollTask);
    }

    private void showLoginRequired() {
        stopPolling();
        realtimeClient.disconnect();
        if (view != null) {
            view.showLoginRequired();
        }
    }
}
