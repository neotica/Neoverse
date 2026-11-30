package id.neotica.neoverse.legacy.model;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ConversationTest {

    @Test
    public void fromJson_parsesPeerAndPreview() throws Exception {
        JSONObject json = new JSONObject("{\"id\":\"c1\",\"peer\":{\"id\":\"u2\","
                + "\"username\":\"jdoe\",\"avatarUrl\":null},\"lastMessage\":\"hi\","
                + "\"createdAt\":10,\"updatedAt\":20}");

        Conversation conversation = Conversation.fromJson(json);

        assertEquals("c1", conversation.id);
        assertEquals("u2", conversation.peerId);
        assertEquals("jdoe", conversation.peerUsername);
        assertEquals("hi", conversation.lastMessage);
        assertEquals(10L, conversation.createdAt);
        assertEquals(20L, conversation.updatedAt);
        assertNull(conversation.peerAvatarUrl);
    }

    @Test
    public void fromJson_missingPeerAndNullPreview() throws Exception {
        JSONObject json = new JSONObject("{\"id\":\"c1\",\"lastMessage\":null}");

        Conversation conversation = Conversation.fromJson(json);

        assertEquals("", conversation.peerId);
        assertEquals("", conversation.peerUsername);
        assertEquals("", conversation.lastMessage);
        assertEquals("Unknown", conversation.displayName());
    }

    @Test
    public void fromJson_missingId_returnsNull() throws Exception {
        assertNull(Conversation.fromJson(new JSONObject("{\"peer\":{}}")));
    }
}
