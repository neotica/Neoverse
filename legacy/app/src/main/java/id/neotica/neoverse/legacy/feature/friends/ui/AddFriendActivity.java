package id.neotica.neoverse.legacy.feature.friends.ui;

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
import id.neotica.neoverse.legacy.feature.auth.login.ui.LoginActivity;
import id.neotica.neoverse.legacy.feature.friends.contract.AddFriendView;
import id.neotica.neoverse.legacy.feature.friends.presenter.AddFriendPresenter;
import id.neotica.neoverse.legacy.utils.CrashCatcher;
import id.neotica.neoverse.legacy.utils.TopBarHelper;

public class AddFriendActivity extends Activity implements AddFriendView {

    private EditText usernameInput;
    private AddFriendPresenter presenter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashCatcher.init(getApplicationContext());
        setContentView(R.layout.activity_add_friend);
        CrashCatcher.showCrashLogIfAny(this);

        AppContainer services = AppContainer.get(this);
        TopBarHelper.setup(this, getString(R.string.add_friend_title), true);

        presenter = new AddFriendPresenter(this, services.authManager,
                services.friendRepository);
        presenter.attach(this);

        usernameInput = (EditText) findViewById(R.id.et_friend_username);
        Button send = (Button) findViewById(R.id.btn_send_friend_request);
        send.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.sendRequest(usernameInput.getText().toString());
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
    public void finishScreen() {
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
