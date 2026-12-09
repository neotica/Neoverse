package id.neotica.neoverse.legacy.feature.friends.contract;

import id.neotica.neoverse.legacy.feature.friends.domain.FriendsData;
import id.neotica.neoverse.legacy.model.Conversation;

public interface FriendsView {

    void render(FriendsData data);

    void showEmpty(boolean empty);

    void showMessage(String message);

    void showError(String error);

    void showLoginRequired();

    void openConversation(Conversation conversation);
}
