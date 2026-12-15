package id.neotica.neoverse.legacy.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.anyBoolean;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.anyInt;

@RunWith(MockitoJUnitRunner.class)
public class AuthManagerTest {

    @Mock Context context;
    @Mock SharedPreferences prefs;
    @Mock SharedPreferences.Editor editor;

    private AuthManager auth;

    @Before
    public void setUp() {
        when(context.getSharedPreferences(anyString(), anyInt())).thenReturn(prefs);
        when(prefs.edit()).thenReturn(editor);
        when(editor.putString(anyString(), anyString())).thenReturn(editor);
        when(editor.putLong(anyString(), anyLong())).thenReturn(editor);
        when(editor.putBoolean(anyString(), anyBoolean())).thenReturn(editor);
        when(editor.remove(anyString())).thenReturn(editor);
        auth = new AuthManager(context);
    }

    @Test
    public void saveSession_persistsAllFields() {
        auth.saveSession("jwt", "refresh", 123L, "user-1", "john");

        verify(editor).putString("jwt_token", "jwt");
        verify(editor).putString("refresh_token", "refresh");
        verify(editor).putLong("expiration_time", 123L);
        verify(editor).putString("user_id", "user-1");
        verify(editor).putString("username", "john");
        verify(editor).putBoolean("os_sso_opted_out", false);
        verify(editor).commit();
    }

    @Test
    public void saveTokens_persistsTokenPair() {
        auth.saveTokens("jwt", "refresh", 456L);

        verify(editor).putString("jwt_token", "jwt");
        verify(editor).putString("refresh_token", "refresh");
        verify(editor).putLong("expiration_time", 456L);
        verify(editor).putBoolean("os_sso_opted_out", false);
        verify(editor).commit();
    }

    @Test
    public void saveUserInfo_persistsIdentity() {
        auth.saveUserInfo("user-1", "john");

        verify(editor).putString("user_id", "user-1");
        verify(editor).putString("username", "john");
        verify(editor).commit();
    }

    @Test
    public void isLoggedIn_trueWithToken() {
        when(prefs.getString("jwt_token", null)).thenReturn("some.token");
        assertTrue(auth.isLoggedIn());
    }

    @Test
    public void isLoggedIn_falseWithoutToken() {
        when(prefs.getString("jwt_token", null)).thenReturn(null);
        assertFalse(auth.isLoggedIn());
    }

    @Test
    public void isExpiredAt_handlesExpiryWindow() {
        when(prefs.getLong("expiration_time", 0L)).thenReturn(1000L);

        assertFalse(auth.isExpiredAt(939L));
        assertTrue(auth.isExpiredAt(940L));
        assertTrue(auth.isExpiredAt(1000L));
    }

    @Test
    public void isExpiredAt_falseWhenExpiryUnknown() {
        when(prefs.getLong("expiration_time", 0L)).thenReturn(0L);
        assertFalse(auth.isExpiredAt(999999L));
    }

    @Test
    public void getAuthHeaders_includesBearerToken() {
        when(prefs.getString("jwt_token", null)).thenReturn("jwt.val");

        Map<String, String> headers = auth.getAuthHeaders();

        assertEquals("Bearer jwt.val", headers.get("Authorization"));
    }

    @Test
    public void getAuthHeaders_nullWithoutToken() {
        when(prefs.getString("jwt_token", null)).thenReturn(null);
        assertNull(auth.getAuthHeaders());
    }

    @Test
    public void getUsernameFromToken_decodesStoredJwt() {
        when(prefs.getString("username", null)).thenReturn(null);
        when(prefs.getString("jwt_token", null))
                .thenReturn("header.eyJ1c2VybmFtZSI6ImpvaG4ifQ.signature");

        assertEquals("john", auth.getUsernameFromToken());
    }

    @Test
    public void getUserIdFromToken_decodesStoredJwt() {
        when(prefs.getString("user_id", null)).thenReturn(null);
        when(prefs.getString("jwt_token", null))
                .thenReturn("header.eyJpZCI6InVzZXItMSJ9.signature");

        assertEquals("user-1", auth.getUserIdFromToken());
    }

    @Test
    public void clear_removesAllKeys() {
        auth.clear();

        verify(editor).remove("jwt_token");
        verify(editor).remove("refresh_token");
        verify(editor).remove("expiration_time");
        verify(editor).remove("user_id");
        verify(editor).remove("username");
        verify(editor).putBoolean("os_sso_opted_out", true);
        verify(editor).commit();
    }

    @Test
    public void saveSession_withEmptyTokenDoesNotClearOsSsoOptOut() {
        auth.saveSession("", "refresh", 123L, "user-1", "john");

        verify(editor, never())
                .putBoolean("os_sso_opted_out", false);
        verify(editor).commit();
    }

    @Test
    public void isOsSsoOptedOut_readsPreference() {
        when(prefs.getBoolean("os_sso_opted_out", false)).thenReturn(true);

        assertTrue(auth.isOsSsoOptedOut());
    }

    @Test
    public void setOsSsoOptedOut_persistsAndCommits() {
        auth.setOsSsoOptedOut(true);

        verify(editor).putBoolean("os_sso_opted_out", true);
        verify(editor).commit();
    }
}
