package id.neotica.neoverse.legacy.feature.settings.presenter;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import id.neotica.neoverse.legacy.BuildConfig;
import id.neotica.neoverse.legacy.feature.chat.data.RealtimeClient;
import id.neotica.neoverse.legacy.feature.settings.contract.SettingsView;
import id.neotica.neoverse.legacy.utils.AuthManager;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class SettingsPresenterTest {

    @Mock AuthManager authManager;
    @Mock RealtimeClient realtimeClient;
    @Mock SettingsView view;

    private SettingsPresenter presenter;

    @Before
    public void setUp() {
        presenter = new SettingsPresenter(authManager, realtimeClient);
        presenter.attach(view);
    }

    @Test
    public void load_rendersStoredUsername() {
        when(authManager.getUsername()).thenReturn("john");

        presenter.load();

        verify(view).renderProfile("john",
                BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")");
    }

    @Test
    public void load_fallsBackToTokenUsername() {
        when(authManager.getUsername()).thenReturn(null);
        when(authManager.getUsernameFromToken()).thenReturn("tokenuser");

        presenter.load();

        verify(view).renderProfile("tokenuser",
                BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")");
    }

    @Test
    public void logout_disconnectsAndClearsSession() {
        presenter.logout();

        verify(realtimeClient).disconnect();
        verify(authManager).clear();
        verify(view).navigateToLogin();
    }
}
