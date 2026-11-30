package id.neotica.neoverse.legacy.feature.home.presenter;

import android.content.Context;
import android.os.Handler;

import java.util.List;

import id.neotica.neoverse.legacy.feature.chat.data.ChatRepository;
import id.neotica.neoverse.legacy.feature.home.contract.HomeView;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.AsyncCall;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

/**
 * MVP presenter for the conversation list.
 */
public class HomePresenter {

    private static final long REFRESH_INTERVAL_MS = 20000L;

    private final Context context;
    private final AuthManager authManager;
    private final ChatRepository chatRepository;
    private final Handler handler = new Handler();

    private HomeView view;
    private boolean loading;
    private boolean autoRefresh;
    private String lastError;

    private final Runnable refreshTask = new Runnable() {
        @Override
        public void run() {
            if (!autoRefresh) {
                return;
            }
            load();
            handler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    public HomePresenter(Context context, AuthManager authManager,
                         ChatRepository chatRepository) {
        this.context = context;
        this.authManager = authManager;
        this.chatRepository = chatRepository;
    }

    public void attach(HomeView view) {
        this.view = view;
    }

    public void detach() {
        stopAutoRefresh();
        this.view = null;
    }

    public void load() {
        if (view == null) {
            return;
        }
        if (!authManager.isLoggedIn()) {
            stopAutoRefresh();
            view.showLoginRequired();
            return;
        }
        if (loading) {
            return;
        }

        loading = true;
        requestConversations(new ResultCallback<List<Conversation>>() {
            @Override
            public void onResult(ApiResult<List<Conversation>> result) {
                loading = false;
                if (view == null) {
                    return;
                }
                if (result.isSuccess()) {
                    lastError = null;
                    List<Conversation> conversations = result.data;
                    view.renderConversations(conversations);
                    view.showEmpty(conversations == null || conversations.isEmpty());
                    return;
                }
                if (result.isUnauthorized()) {
                    stopAutoRefresh();
                    view.showLoginRequired();
                    return;
                }
                String message = result.errorMessage == null
                        ? "Unable to load chats"
                        : result.errorMessage;
                if (!message.equals(lastError)) {
                    lastError = message;
                    view.showError(message);
                }
            }
        });
    }

    public void startAutoRefresh() {
        if (autoRefresh) {
            return;
        }
        autoRefresh = true;
        handler.postDelayed(refreshTask, REFRESH_INTERVAL_MS);
    }

    public void stopAutoRefresh() {
        autoRefresh = false;
        handler.removeCallbacks(refreshTask);
    }

    // --- I/O seam: overridden in tests to run synchronously ---

    void requestConversations(ResultCallback<List<Conversation>> callback) {
        new AsyncCall<List<Conversation>>(context, null,
                new AsyncCall.Work<List<Conversation>>() {
                    @Override
                    public ApiResult<List<Conversation>> run() {
                        return chatRepository.getConversations();
                    }
                }, callback).execute();
    }
}
