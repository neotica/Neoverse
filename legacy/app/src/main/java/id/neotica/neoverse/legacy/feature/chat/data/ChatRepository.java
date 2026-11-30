package id.neotica.neoverse.legacy.feature.chat.data;

import java.util.List;

import id.neotica.neoverse.legacy.model.ChatMessage;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ApiResult;

public interface ChatRepository {

    ApiResult<List<Conversation>> getConversations();

    ApiResult<Conversation> getOrCreateConversation(String username);

    ApiResult<List<ChatMessage>> getMessages(String conversationId, String after);

    ApiResult<ChatMessage> sendMessage(String conversationId, String clientMessageId, String body);

    ApiResult<Void> deleteConversation(String conversationId);
}
