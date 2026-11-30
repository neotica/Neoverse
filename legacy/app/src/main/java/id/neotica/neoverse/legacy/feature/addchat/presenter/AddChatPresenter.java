package id.neotica.neoverse.legacy.feature.addchat.presenter;

import android.content.Context;

import id.neotica.neoverse.legacy.feature.addchat.contract.AddChatView;
import id.neotica.neoverse.legacy.feature.chat.data.ChatRepository;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.AsyncCall;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

public class AddChatPresenter {

    private final Context context;
    private final AuthManager authManager;
    private final ChatRepository chatRepository;

    private AddChatView view;

    public AddChatPresenter(Context context, AuthManager authManager,
                            ChatRepository chatRepository) {
        this.context = context;
        this.authManager = authManager;
        this.chatRepository = chatRepository;
    }

    public void attach(AddChatView view) {
        this.view = view;
    }

    public void detach() {
        this.view = null;
    }

    public void startChat(String username) {
        String target = username == null ? "" : username.trim();
        if (target.length() == 0) {
            if (view != null) {
                view.showUsernameError();
            }
            return;
        }
        if (!authManager.isLoggedIn()) {
            if (view != null) {
                view.showLoginRequired();
            }
            return;
        }

        requestCreate(target, new ResultCallback<Conversation>() {
            @Override
            public void onResult(ApiResult<Conversation> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess() && result.data != null) {
                    view.navigateToChat(result.data);
                    return;
                }
                if (result.isUnauthorized()) {
                    view.showLoginRequired();
                    return;
                }
                view.showMessage(result.errorMessage == null
                        ? "Unable to start chat"
                        : result.errorMessage);
            }
        });
    }

    // --- I/O seam: overridden in tests to run synchronously ---

    void requestCreate(final String username, ResultCallback<Conversation> callback) {
        new AsyncCall<Conversation>(context, "Starting chat...",
                new AsyncCall.Work<Conversation>() {
                    @Override
                    public ApiResult<Conversation> run() {
                        return chatRepository.getOrCreateConversation(username);
                    }
                }, callback).execute();
    }
}
