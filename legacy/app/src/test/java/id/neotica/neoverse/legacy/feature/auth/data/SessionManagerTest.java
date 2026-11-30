package id.neotica.neoverse.legacy.feature.auth.data;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.utils.AuthManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class SessionManagerTest {

    @Mock AuthManager authManager;
    @Mock AuthRepository authRepository;

    private SessionManager sessionManager;

    @Before
    public void setUp() {
        sessionManager = new SessionManager(authManager, authRepository);
    }

    @Test
    public void getValidAccessToken_returnsFreshTokenWithoutRefresh() {
        when(authManager.getToken()).thenReturn("fresh");
        when(authManager.isExpired()).thenReturn(false);

        assertEquals("fresh", sessionManager.getValidAccessToken());
        verify(authRepository, never()).refresh("refresh");
    }

    @Test
    public void getValidAccessToken_refreshesExpiredToken() {
        when(authManager.getToken()).thenReturn("old");
        when(authManager.isExpired()).thenReturn(true);
        when(authManager.getRefreshToken()).thenReturn("refresh");
        when(authRepository.refresh("refresh")).thenReturn(ApiResult.success(
                new AuthSession("new", "new-refresh", 2000L, "", "")));

        assertEquals("new", sessionManager.getValidAccessToken());
        verify(authManager).saveTokens("new", "new-refresh", 2000L);
    }

    @Test
    public void refreshAccessToken_clearsSessionOnUnauthorized() {
        when(authManager.getToken()).thenReturn("old");
        when(authManager.isExpired()).thenReturn(true);
        when(authManager.getRefreshToken()).thenReturn("refresh");
        when(authRepository.refresh("refresh"))
                .thenReturn(ApiResult.<AuthSession>error("expired", 401));

        assertNull(sessionManager.refreshAccessToken());
        verify(authManager).clear();
    }

    @Test
    public void getValidAccessToken_nullWithoutToken() {
        when(authManager.getToken()).thenReturn(null);
        assertNull(sessionManager.getValidAccessToken());
    }

    @Test
    public void forceRefreshAccessToken_refreshesEvenWhenTokenLooksFresh() {
        when(authManager.getRefreshToken()).thenReturn("refresh");
        when(authRepository.refresh("refresh")).thenReturn(ApiResult.success(
                new AuthSession("new", "new-refresh", 3000L, "", "")));

        assertEquals("new", sessionManager.forceRefreshAccessToken());
        verify(authManager).saveTokens("new", "new-refresh", 3000L);
    }
}
