package id.neotica.neoverse.legacy.feature.settings.presenter;

import id.neotica.neoverse.legacy.BuildConfig;
import id.neotica.neoverse.legacy.feature.chat.data.RealtimeClient;
import id.neotica.neoverse.legacy.feature.settings.contract.SettingsView;
import id.neotica.neoverse.legacy.utils.AuthManager;

public class SettingsPresenter {

    private final AuthManager authManager;
    private final RealtimeClient realtimeClient;

    private SettingsView view;

    public SettingsPresenter(AuthManager authManager, RealtimeClient realtimeClient) {
        this.authManager = authManager;
        this.realtimeClient = realtimeClient;
    }

    public void attach(SettingsView view) {
        this.view = view;
    }

    public void detach() {
        this.view = null;
    }

    public void load() {
        if (view == null) {
            return;
        }
        String username = authManager.getUsername();
        if (username == null || username.length() == 0) {
            username = authManager.getUsernameFromToken();
        }
        if (username == null || username.length() == 0) {
            username = "User";
        }
        String version = BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")";
        view.renderProfile(username, version);
    }

    public void logout() {
        realtimeClient.disconnect();
        authManager.clear();
        if (view != null) {
            view.navigateToLogin();
        }
    }
}
