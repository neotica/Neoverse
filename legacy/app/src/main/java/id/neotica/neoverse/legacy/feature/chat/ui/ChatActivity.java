package id.neotica.neoverse.legacy.feature.chat.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import id.neotica.neoverse.legacy.R;
import id.neotica.neoverse.legacy.di.AppContainer;
import id.neotica.neoverse.legacy.feature.auth.login.ui.LoginActivity;
import id.neotica.neoverse.legacy.feature.chat.contract.ChatView;
import id.neotica.neoverse.legacy.feature.chat.presenter.ChatPresenter;
import id.neotica.neoverse.legacy.model.ChatMessage;
import id.neotica.neoverse.legacy.utils.CrashCatcher;
import id.neotica.neoverse.legacy.utils.TopBarHelper;

public class ChatActivity extends Activity implements ChatView {

    public static final String EXTRA_CONVERSATION_ID = "conversation_id";
    public static final String EXTRA_PEER_USERNAME = "peer_username";
    public static final String EXTRA_CURRENT_USER_ID = "current_user_id";

    private ChatPresenter presenter;
    private MessageAdapter adapter;
    private ListView messageList;
    private EditText messageInput;
    private Button sendButton;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashCatcher.init(getApplicationContext());

        String conversationId = getIntent().getStringExtra(EXTRA_CONVERSATION_ID);
        if (conversationId == null || conversationId.length() == 0) {
            finish();
            return;
        }

        String peerUsername = getIntent().getStringExtra(EXTRA_PEER_USERNAME);
        if (peerUsername == null || peerUsername.length() == 0) {
            peerUsername = getString(R.string.chat_title);
        }
        AppContainer services = AppContainer.get(this);
        String currentUserId = getIntent().getStringExtra(EXTRA_CURRENT_USER_ID);
        if (currentUserId == null || currentUserId.length() == 0) {
            currentUserId = services.authManager.getUserId();
        }
        if (currentUserId == null || currentUserId.length() == 0) {
            currentUserId = services.authManager.getUserIdFromToken();
        }

        setContentView(R.layout.activity_chat);
        CrashCatcher.showCrashLogIfAny(this);

        TopBarHelper.setup(this, peerUsername, true, R.drawable.ic_delete,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmDelete();
                    }
                });

        presenter = new ChatPresenter(this, services.chatRepository,
                services.realtimeClient, conversationId,
                currentUserId == null ? "" : currentUserId);
        presenter.attach(this);

        messageList = (ListView) findViewById(R.id.lv_messages);
        emptyView = (TextView) findViewById(R.id.tv_chat_empty);
        messageInput = (EditText) findViewById(R.id.et_message);
        sendButton = (Button) findViewById(R.id.btn_send);

        adapter = new MessageAdapter(this, currentUserId == null ? "" : currentUserId);
        messageList.setAdapter(adapter);
        messageList.setTranscriptMode(ListView.TRANSCRIPT_MODE_ALWAYS_SCROLL);

        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendCurrentMessage();
            }
        });

        messageInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    sendCurrentMessage();
                    return true;
                }
                return false;
            }
        });
    }

    private void sendCurrentMessage() {
        presenter.sendMessage(messageInput.getText().toString());
        hideKeyboard();
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm =
                    (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(messageInput.getWindowToken(), 0);
        } catch (Exception ignored) {
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.chat_delete_title)
                .setMessage(R.string.chat_delete_message)
                .setPositiveButton(R.string.common_ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        presenter.deleteConversation();
                    }
                })
                .setNegativeButton(R.string.common_cancel, null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (presenter != null) {
            presenter.resume();
        }
    }

    @Override
    protected void onPause() {
        if (presenter != null) {
            presenter.pause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }

    @Override
    public void renderMessages(List<ChatMessage> messages, String currentUserId) {
        adapter.setItems(messages);
        if (messages != null && messages.size() > 0) {
            messageList.setSelection(messages.size() - 1);
        }
    }

    @Override
    public void showEmpty(boolean empty) {
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    @Override
    public void clearComposer() {
        messageInput.setText("");
    }

    @Override
    public void setSending(boolean sending) {
        sendButton.setEnabled(!sending);
    }

    @Override
    public void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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
    public void navigateBack() {
        finish();
    }
}
