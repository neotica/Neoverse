package id.neotica.neoverse.legacy.feature.chat.contract;

import java.util.List;

import id.neotica.neoverse.legacy.model.ChatMessage;

public interface ChatView {

    void renderMessages(List<ChatMessage> messages, String currentUserId);

    void showEmpty(boolean empty);

    void clearComposer();

    void setSending(boolean sending);

    void showMessage(String message);

    void showError(String error);

    void showLoginRequired();

    void navigateBack();
}
