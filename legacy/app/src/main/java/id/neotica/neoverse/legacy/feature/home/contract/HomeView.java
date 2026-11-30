package id.neotica.neoverse.legacy.feature.home.contract;

import java.util.List;

import id.neotica.neoverse.legacy.model.Conversation;

public interface HomeView {

    void showLoginRequired();

    void renderConversations(List<Conversation> conversations);

    void showEmpty(boolean empty);

    void showError(String message);
}
