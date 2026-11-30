package id.neotica.neoverse.legacy.feature.settings.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import id.neotica.neoverse.legacy.R;
import id.neotica.neoverse.legacy.di.AppContainer;
import id.neotica.neoverse.legacy.feature.auth.login.ui.LoginActivity;
import id.neotica.neoverse.legacy.feature.settings.contract.SettingsView;
import id.neotica.neoverse.legacy.feature.settings.presenter.SettingsPresenter;
import id.neotica.neoverse.legacy.utils.CrashCatcher;
import id.neotica.neoverse.legacy.utils.TopBarHelper;

public class SettingsActivity extends Activity implements SettingsView {

    private SettingsPresenter presenter;
    private TextView usernameView;
    private TextView versionView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashCatcher.init(getApplicationContext());
        setContentView(R.layout.activity_settings);
        CrashCatcher.showCrashLogIfAny(this);

        TopBarHelper.setup(this, getString(R.string.settings_title), true);

        AppContainer services = AppContainer.get(this);
        presenter = new SettingsPresenter(services.authManager, services.realtimeClient);
        presenter.attach(this);

        usernameView = (TextView) findViewById(R.id.tv_settings_username);
        versionView = (TextView) findViewById(R.id.tv_settings_version);
        Button logout = (Button) findViewById(R.id.btn_logout);
        logout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.logout();
            }
        });

        presenter.load();
    }

    @Override
    public void renderProfile(String username, String version) {
        usernameView.setText(getString(R.string.settings_signed_in_as, username));
        versionView.setText(version);
    }

    @Override
    public void navigateToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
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
