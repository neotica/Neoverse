package id.neotica.neoverse.legacy.feature.settings.contract;

public interface SettingsView {

    void renderProfile(String username, String version);

    void navigateToLogin();
}
