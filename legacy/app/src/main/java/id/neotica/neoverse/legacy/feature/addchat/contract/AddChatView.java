package id.neotica.neoverse.legacy.feature.addchat.contract;

import id.neotica.neoverse.legacy.model.Conversation;

public interface AddChatView {

    void showUsernameError();

    void showMessage(String message);

    void showLoginRequired();

    void navigateToChat(Conversation conversation);
}
