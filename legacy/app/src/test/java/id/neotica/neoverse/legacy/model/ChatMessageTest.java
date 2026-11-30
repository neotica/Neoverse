package id.neotica.neoverse.legacy.model;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ChatMessageTest {

    @Test
    public void fromJson_parsesMessage() throws Exception {
        JSONObject json = new JSONObject("{\"id\":\"m1\",\"conversationId\":\"c1\","
                + "\"senderId\":\"u2\",\"body\":\"hello\",\"createdAt\":123}");

        ChatMessage message = ChatMessage.fromJson(json);

        assertEquals("m1", message.id);
        assertEquals("c1", message.conversationId);
        assertEquals("u2", message.senderId);
        assertEquals("hello", message.body);
        assertEquals(123L, message.createdAt);
    }

    @Test
    public void fromJson_requiresIds() throws Exception {
        assertNull(ChatMessage.fromJson(new JSONObject("{\"conversationId\":\"c1\"}")));
        assertNull(ChatMessage.fromJson(new JSONObject("{\"id\":\"m1\"}")));
    }

    @Test
    public void equality_usesMessageId() {
        ChatMessage first = new ChatMessage("m1", "c1", "u2", "hello", 1L);
        ChatMessage same = new ChatMessage("m1", "c1", "u2", "different body", 2L);
        ChatMessage other = new ChatMessage("m2", "c1", "u2", "hello", 1L);

        assertTrue(first.equals(same));
        assertEquals(first.hashCode(), same.hashCode());
        assertFalse(first.equals(other));
    }
}
