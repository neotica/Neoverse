package id.neotica.neoverse.legacy.feature.auth.data;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class AuthSessionTest {

    @Test
    public void fromJson_parsesTokenPair() throws Exception {
        JSONObject json = new JSONObject("{\"token\":\"jwt\",\"refreshToken\":\"ref\","
                + "\"expirationTime\":123}");

        AuthSession session = AuthSession.fromJson(json);

        assertEquals("jwt", session.token);
        assertEquals("ref", session.refreshToken);
        assertEquals(123L, session.expirationTime);
    }

    @Test
    public void fromJson_missingToken_returnsNull() throws Exception {
        assertNull(AuthSession.fromJson(new JSONObject("{\"refreshToken\":\"ref\"}")));
    }

    @Test
    public void withUserInfo_copiesTokens() {
        AuthSession session = new AuthSession("jwt", "ref", 123L, "", "");
        AuthSession withUser = session.withUserInfo("u1", "john");

        assertEquals("jwt", withUser.token);
        assertEquals("ref", withUser.refreshToken);
        assertEquals(123L, withUser.expirationTime);
        assertEquals("u1", withUser.userId);
        assertEquals("john", withUser.username);
    }
}
