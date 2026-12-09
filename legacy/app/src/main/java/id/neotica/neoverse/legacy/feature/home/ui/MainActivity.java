package id.neotica.neoverse.legacy.feature.home.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import id.neotica.neoverse.legacy.R;
import id.neotica.neoverse.legacy.di.AppContainer;
import id.neotica.neoverse.legacy.feature.addchat.ui.AddChatActivity;
import id.neotica.neoverse.legacy.feature.chat.ui.ChatActivity;
import id.neotica.neoverse.legacy.feature.friends.ui.FriendsActivity;
import id.neotica.neoverse.legacy.feature.home.contract.HomeView;
import id.neotica.neoverse.legacy.feature.home.presenter.HomePresenter;
import id.neotica.neoverse.legacy.feature.settings.ui.SettingsActivity;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.utils.CrashCatcher;
import id.neotica.neoverse.legacy.utils.TopBarHelper;

public class MainActivity extends Activity implements HomeView {

    private HomePresenter presenter;
    private ConversationAdapter adapter;
    private TextView emptyView;
    private AppContainer services;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashCatcher.init(getApplicationContext());
        setContentView(R.layout.activity_main);
        CrashCatcher.showCrashLogIfAny(this);

        services = AppContainer.get(this);

        TopBarHelper.setup(this, getString(R.string.app_name), false,
                R.drawable.ic_add, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MainActivity.this, AddChatActivity.class));
                    }
                });

        presenter = new HomePresenter(this, services.authManager, services.chatRepository);
        presenter.attach(this);

        ListView listView = (ListView) findViewById(R.id.lv_conversations);
        emptyView = (TextView) findViewById(R.id.tv_home_empty);
        adapter = new ConversationAdapter(this);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                openConversation(adapter.getItem(position));
            }
        });

        Button friends = (Button) findViewById(R.id.btn_friends);
        friends.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, FriendsActivity.class));
            }
        });

        Button settings = (Button) findViewById(R.id.btn_settings);
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        presenter.load();
        presenter.startAutoRefresh();
    }

    @Override
    protected void onPause() {
        presenter.stopAutoRefresh();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }

    private void openConversation(Conversation conversation) {
        String currentUserId = services.authManager.getUserId();
        if (currentUserId == null || currentUserId.length() == 0) {
            currentUserId = services.authManager.getUserIdFromToken();
        }
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_CONVERSATION_ID, conversation.id);
        intent.putExtra(ChatActivity.EXTRA_PEER_USERNAME, conversation.displayName());
        intent.putExtra(ChatActivity.EXTRA_CURRENT_USER_ID, currentUserId == null ? "" : currentUserId);
        startActivity(intent);
    }

    @Override
    public void showLoginRequired() {
        Intent intent = new Intent(this,
                id.neotica.neoverse.legacy.feature.auth.login.ui.LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void renderConversations(List<Conversation> conversations) {
        adapter.setItems(conversations);
    }

    @Override
    public void showEmpty(boolean empty) {
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    @Override
    public void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
