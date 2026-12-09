package id.neotica.neoverse.legacy.feature.friends.presenter;

import android.content.Context;

import java.util.List;

import id.neotica.neoverse.legacy.feature.chat.data.ChatRepository;
import id.neotica.neoverse.legacy.feature.friends.contract.FriendsView;
import id.neotica.neoverse.legacy.feature.friends.data.FriendRepository;
import id.neotica.neoverse.legacy.feature.friends.domain.FriendsData;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.model.Friend;
import id.neotica.neoverse.legacy.model.FriendRequest;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.AsyncCall;
import id.neotica.neoverse.legacy.network.ResultCallback;
import id.neotica.neoverse.legacy.utils.AuthManager;

public class FriendsPresenter {

    private final Context context;
    private final AuthManager authManager;
    private final FriendRepository friendRepository;
    private final ChatRepository chatRepository;

    private FriendsView view;

    public FriendsPresenter(Context context, AuthManager authManager,
                            FriendRepository friendRepository,
                            ChatRepository chatRepository) {
        this.context = context;
        this.authManager = authManager;
        this.friendRepository = friendRepository;
        this.chatRepository = chatRepository;
    }

    public void attach(FriendsView view) {
        this.view = view;
    }

    public void detach() {
        this.view = null;
    }

    public void load() {
        if (view == null) {
            return;
        }
        if (!authManager.isLoggedIn()) {
            view.showLoginRequired();
            return;
        }
        requestLoad(true, new ResultCallback<FriendsData>() {
            @Override
            public void onResult(ApiResult<FriendsData> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess() && result.data != null) {
                    view.render(result.data);
                    view.showEmpty(result.data.isEmpty());
                    return;
                }
                if (result.isUnauthorized()) {
                    view.showLoginRequired();
                    return;
                }
                view.showError(result.errorMessage == null
                        ? "Unable to load friends"
                        : result.errorMessage);
            }
        });
    }

    public void acceptRequest(final FriendRequest request) {
        requestAccept(request.id, new ResultCallback<Friend>() {
            @Override
            public void onResult(ApiResult<Friend> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess()) {
                    view.showMessage("Friend added.");
                    reload();
                    return;
                }
                if (result.isUnauthorized()) {
                    view.showLoginRequired();
                    return;
                }
                view.showMessage(result.errorMessage == null
                        ? "Unable to accept request"
                        : result.errorMessage);
            }
        });
    }

    public void declineOrCancelRequest(final FriendRequest request) {
        requestDeclineOrCancel(request.id, new ResultCallback<Void>() {
            @Override
            public void onResult(ApiResult<Void> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess()) {
                    view.showMessage(request.incoming ? "Request declined." : "Request cancelled.");
                    reload();
                    return;
                }
                if (result.isUnauthorized()) {
                    view.showLoginRequired();
                    return;
                }
                view.showMessage(result.errorMessage == null
                        ? "Unable to update request"
                        : result.errorMessage);
            }
        });
    }

    public void unfriend(final Friend friend) {
        requestUnfriend(friend.id, new ResultCallback<Void>() {
            @Override
            public void onResult(ApiResult<Void> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess()) {
                    view.showMessage("Friend removed.");
                    reload();
                    return;
                }
                if (result.isUnauthorized()) {
                    view.showLoginRequired();
                    return;
                }
                view.showMessage(result.errorMessage == null
                        ? "Unable to remove friend"
                        : result.errorMessage);
            }
        });
    }

    public void startChat(final Friend friend) {
        requestStartChat(friend.username, new ResultCallback<Conversation>() {
            @Override
            public void onResult(ApiResult<Conversation> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess() && result.data != null) {
                    view.openConversation(result.data);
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

    private void reload() {
        requestLoad(false, new ResultCallback<FriendsData>() {
            @Override
            public void onResult(ApiResult<FriendsData> result) {
                if (view == null) {
                    return;
                }
                if (result.isSuccess() && result.data != null) {
                    view.render(result.data);
                    view.showEmpty(result.data.isEmpty());
                }
            }
        });
    }

    // --- I/O seams: overridden in tests to run synchronously ---

    void requestLoad(boolean showLoading, ResultCallback<FriendsData> callback) {
        new AsyncCall<FriendsData>(context, showLoading ? "Loading friends..." : null,
                new AsyncCall.Work<FriendsData>() {
                    @Override
                    public ApiResult<FriendsData> run() {
                        ApiResult<List<Friend>> friendsResult = friendRepository.getFriends();
                        if (!friendsResult.isSuccess()) {
                            return ApiResult.error(friendsResult.errorMessage,
                                    friendsResult.statusCode);
                        }
                        ApiResult<List<FriendRequest>> requestsResult =
                                friendRepository.getFriendRequests();
                        if (!requestsResult.isSuccess()) {
                            return ApiResult.error(requestsResult.errorMessage,
                                    requestsResult.statusCode);
                        }
                        return ApiResult.success(new FriendsData(
                                requestsResult.data, friendsResult.data), 200);
                    }
                }, callback).execute();
    }

    void requestAccept(final String requestId, ResultCallback<Friend> callback) {
        new AsyncCall<Friend>(context, null, new AsyncCall.Work<Friend>() {
            @Override
            public ApiResult<Friend> run() {
                return friendRepository.acceptFriendRequest(requestId);
            }
        }, callback).execute();
    }

    void requestDeclineOrCancel(final String requestId, ResultCallback<Void> callback) {
        new AsyncCall<Void>(context, null, new AsyncCall.Work<Void>() {
            @Override
            public ApiResult<Void> run() {
                return friendRepository.declineOrCancelFriendRequest(requestId);
            }
        }, callback).execute();
    }

    void requestUnfriend(final String userId, ResultCallback<Void> callback) {
        new AsyncCall<Void>(context, null, new AsyncCall.Work<Void>() {
            @Override
            public ApiResult<Void> run() {
                return friendRepository.unfriend(userId);
            }
        }, callback).execute();
    }

    void requestStartChat(final String username, ResultCallback<Conversation> callback) {
        new AsyncCall<Conversation>(context, "Opening chat...",
                new AsyncCall.Work<Conversation>() {
                    @Override
                    public ApiResult<Conversation> run() {
                        return chatRepository.getOrCreateConversation(username);
                    }
                }, callback).execute();
    }
}
