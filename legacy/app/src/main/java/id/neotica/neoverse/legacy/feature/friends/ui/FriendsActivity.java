package id.neotica.neoverse.legacy.feature.friends.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import id.neotica.neoverse.legacy.R;
import id.neotica.neoverse.legacy.di.AppContainer;
import id.neotica.neoverse.legacy.feature.auth.login.ui.LoginActivity;
import id.neotica.neoverse.legacy.feature.chat.ui.ChatActivity;
import id.neotica.neoverse.legacy.feature.friends.contract.FriendsView;
import id.neotica.neoverse.legacy.feature.friends.domain.FriendsData;
import id.neotica.neoverse.legacy.feature.friends.presenter.FriendsPresenter;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.model.Friend;
import id.neotica.neoverse.legacy.model.FriendRequest;
import id.neotica.neoverse.legacy.utils.CrashCatcher;
import id.neotica.neoverse.legacy.utils.TopBarHelper;

public class FriendsActivity extends Activity implements FriendsView, FriendsAdapter.Listener {

    private FriendsPresenter presenter;
    private FriendsAdapter adapter;
    private TextView emptyView;
    private AppContainer services;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashCatcher.init(getApplicationContext());
        setContentView(R.layout.activity_friends);
        CrashCatcher.showCrashLogIfAny(this);

        services = AppContainer.get(this);
        TopBarHelper.setup(this, getString(R.string.friends_title), true,
                R.drawable.ic_add, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(FriendsActivity.this, AddFriendActivity.class));
                    }
                });

        presenter = new FriendsPresenter(this, services.authManager,
                services.friendRepository, services.chatRepository);
        presenter.attach(this);

        ListView listView = (ListView) findViewById(R.id.lv_friends);
        emptyView = (TextView) findViewById(R.id.tv_friends_empty);
        adapter = new FriendsAdapter(this, this);
        listView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        presenter.load();
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }

    @Override
    public void render(FriendsData data) {
        adapter.setData(data);
    }

    @Override
    public void showEmpty(boolean empty) {
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    @Override
    public void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void showError(String error) {
        Toast.makeText(this, error, Toast.LENGTH_LONG).show();
    }

    @Override
    public void showLoginRequired() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void openConversation(Conversation conversation) {
        String currentUserId = services.authManager.getUserId();
        if (currentUserId == null || currentUserId.length() == 0) {
            currentUserId = services.authManager.getUserIdFromToken();
        }
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_CONVERSATION_ID, conversation.id);
        intent.putExtra(ChatActivity.EXTRA_PEER_USERNAME, conversation.displayName());
        intent.putExtra(ChatActivity.EXTRA_CURRENT_USER_ID,
                currentUserId == null ? "" : currentUserId);
        startActivity(intent);
    }

    @Override
    public void onAccept(FriendRequest request) {
        presenter.acceptRequest(request);
    }

    @Override
    public void onDeclineOrCancel(FriendRequest request) {
        presenter.declineOrCancelRequest(request);
    }

    @Override
    public void onChat(Friend friend) {
        presenter.startChat(friend);
    }

    @Override
    public void onUnfriend(Friend friend) {
        presenter.unfriend(friend);
    }
}
