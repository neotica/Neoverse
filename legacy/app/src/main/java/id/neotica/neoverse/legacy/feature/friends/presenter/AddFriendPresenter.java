package id.neotica.neoverse.legacy.feature.friends.presenter;

import android.content.Context;

import id.neotica.neoverse.legacy.feature.friends.contract.AddFriendView;
import id.neotica.neoverse.legacy.feature.friends.data.FriendRepository;
import id.neotica.neoverse.legacy.model.FriendRequest;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.AsyncCall;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

public class AddFriendPresenter {

    private final Context context;
    private final AuthManager authManager;
    private final FriendRepository friendRepository;

    private AddFriendView view;

    public AddFriendPresenter(Context context, AuthManager authManager,
                              FriendRepository friendRepository) {
        this.context = context;
        this.authManager = authManager;
        this.friendRepository = friendRepository;
    }

    public void attach(AddFriendView view) {
        this.view = view;
    }

    public void detach() {
        this.view = null;
    }

    public void sendRequest(String username) {
        final String target = username == null ? "" : username.trim();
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
        requestSend(target, new ResultCallback<FriendRequest>() {
            @Override
            public void onResult(ApiResult<FriendRequest> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess()) {
                    view.showMessage("Friend request sent.");
                    view.finishScreen();
                    return;
                }
                if (result.isUnauthorized()) {
                    view.showLoginRequired();
                    return;
                }
                view.showMessage(result.errorMessage == null
                        ? "Unable to send friend request"
                        : result.errorMessage);
            }
        });
    }

    // --- I/O seam: overridden in tests to run synchronously ---

    void requestSend(final String username, ResultCallback<FriendRequest> callback) {
        new AsyncCall<FriendRequest>(context, "Sending...",
                new AsyncCall.Work<FriendRequest>() {
                    @Override
                    public ApiResult<FriendRequest> run() {
                        return friendRepository.sendFriendRequest(username);
                    }
                }, callback).execute();
    }
}
