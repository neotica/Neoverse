package id.neotica.neoverse.legacy.utils;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class NeoticaOsAccountSyncTest {

    @Mock ContentResolver resolver;
    @Mock AuthManager authManager;
    @Mock Cursor cursor;

    @Before
    public void setUp() {
        when(authManager.isLoggedIn()).thenReturn(false);
        when(authManager.isOsSsoOptedOut()).thenReturn(false);
    }

    @Test
    public void importsValidSessionIntoEmptyLocalState() {
        stubQuery(cursor);
        when(cursor.moveToFirst()).thenReturn(true);
        when(cursor.getColumnIndex("signed_in")).thenReturn(0);
        when(cursor.getInt(0)).thenReturn(1);
        when(cursor.getColumnIndex("username")).thenReturn(1);
        when(cursor.getString(1)).thenReturn(" john ");
        when(cursor.getColumnIndex("token")).thenReturn(2);
        when(cursor.isNull(2)).thenReturn(false);
        when(cursor.getString(2)).thenReturn("access-token");
        when(cursor.getColumnIndex("refresh_token")).thenReturn(3);
        when(cursor.isNull(3)).thenReturn(false);
        when(cursor.getString(3)).thenReturn("refresh-token");
        when(cursor.getColumnIndex("expiration_time")).thenReturn(4);
        when(cursor.isNull(4)).thenReturn(false);
        when(cursor.getLong(4)).thenReturn(1234L);
        when(authManager.getUserIdFromToken()).thenReturn("user-1");

        assertTrue(NeoticaOsAccountSync.bootstrapIfNeeded(resolver, authManager));

        verify(authManager).saveTokens("access-token", "refresh-token", 1234L);
        verify(authManager).saveUserInfo("user-1", "john");
        verify(cursor).close();
    }

    @Test
    public void skipsExistingLocalSession() {
        when(authManager.isLoggedIn()).thenReturn(true);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(resolver, authManager));
        verifyZeroInteractions(resolver);
    }

    @Test
    public void skipsWhenOsSsoOptedOut() {
        when(authManager.isOsSsoOptedOut()).thenReturn(true);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(resolver, authManager));
        verifyZeroInteractions(resolver);
    }

    @Test
    public void returnsFalseWhenProviderIsMissing() {
        stubQuery(null);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(resolver, authManager));
        verify(authManager, never()).saveTokens(any(String.class), any(String.class), anyLong());
        verify(authManager, never()).saveUserInfo(any(String.class), any(String.class));
    }

    @Test
    public void returnsFalseWhenQueryIsDenied() {
        when(resolver.query(
                (Uri) any(),
                (String[]) any(),
                (String) any(),
                (String[]) any(),
                (String) any()
        )).thenThrow(new SecurityException("denied"));

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(resolver, authManager));
        verify(authManager, never()).saveTokens(any(String.class), any(String.class), anyLong());
        verify(authManager, never()).saveUserInfo(any(String.class), any(String.class));
    }

    @Test
    public void ignoresSignedOutRow() {
        stubQuery(cursor);
        when(cursor.moveToFirst()).thenReturn(true);
        when(cursor.getColumnIndex("signed_in")).thenReturn(0);
        when(cursor.getInt(0)).thenReturn(0);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(resolver, authManager));
        verify(cursor).close();
        verify(authManager, never()).saveTokens(any(String.class), any(String.class), anyLong());
        verify(authManager, never()).saveUserInfo(any(String.class), any(String.class));
    }

    @Test
    public void ignoresEmptyToken() {
        stubQuery(cursor);
        when(cursor.moveToFirst()).thenReturn(true);
        when(cursor.getColumnIndex("signed_in")).thenReturn(0);
        when(cursor.getInt(0)).thenReturn(1);
        when(cursor.getColumnIndex("token")).thenReturn(1);
        when(cursor.isNull(1)).thenReturn(false);
        when(cursor.getString(1)).thenReturn("");

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(resolver, authManager));
        verify(cursor).close();
        verify(authManager, never()).saveTokens(any(String.class), any(String.class), anyLong());
        verify(authManager, never()).saveUserInfo(any(String.class), any(String.class));
    }

    private void stubQuery(Cursor result) {
        when(resolver.query(
                (Uri) any(),
                (String[]) any(),
                (String) any(),
                (String[]) any(),
                (String) any()
        )).thenReturn(result);
    }
}
