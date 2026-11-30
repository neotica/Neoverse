package id.neotica.neoverse.legacy.feature.chat.data;

import id.neotica.neoverse.legacy.model.ChatMessage;
import id.neotica.neoverse.legacy.model.Conversation;

public interface RealtimeClient {

    interface Listener {
        void onMessage(ChatMessage message);

        void onConversationUpdated(Conversation conversation);

        void onConnected();

        void onDisconnected();

        void onAuthFailure();
    }

    void connect(Listener listener);

    void disconnect();

    boolean isConnected();
}
