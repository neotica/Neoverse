package id.neotica.neoverse.legacy.feature.addchat.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import id.neotica.neoverse.legacy.R;
import id.neotica.neoverse.legacy.di.AppContainer;
import id.neotica.neoverse.legacy.feature.addchat.contract.AddChatView;
import id.neotica.neoverse.legacy.feature.addchat.presenter.AddChatPresenter;
import id.neotica.neoverse.legacy.feature.auth.login.ui.LoginActivity;
import id.neotica.neoverse.legacy.feature.chat.ui.ChatActivity;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.utils.CrashCatcher;
import id.neotica.neoverse.legacy.utils.TopBarHelper;

public class AddChatActivity extends Activity implements AddChatView {

    private EditText usernameInput;
    private AddChatPresenter presenter;
    private AppContainer services;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashCatcher.init(getApplicationContext());
        setContentView(R.layout.activity_add_chat);
        CrashCatcher.showCrashLogIfAny(this);

        services = AppContainer.get(this);
        TopBarHelper.setup(this, getString(R.string.add_chat_title), true);

        presenter = new AddChatPresenter(this, services.authManager, services.chatRepository);
        presenter.attach(this);

        usernameInput = (EditText) findViewById(R.id.et_chat_username);
        Button start = (Button) findViewById(R.id.btn_start_chat);
        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.startChat(usernameInput.getText().toString());
            }
        });

        findViewById(R.id.layout_root).setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                InputMethodManager imm =
                        (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                return false;
            }
        });
    }

    @Override
    public void showUsernameError() {
        usernameInput.setError(getString(R.string.common_error_enter_username));
    }

    @Override
    public void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    public void showLoginRequired() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void navigateToChat(Conversation conversation) {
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
        finish();
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }
}
