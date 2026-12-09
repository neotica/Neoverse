package id.neotica.neoverse.legacy.di;

import android.content.Context;

import id.neotica.neoverse.legacy.feature.auth.data.AuthRepository;
import id.neotica.neoverse.legacy.feature.auth.data.AuthRepositoryImpl;
import id.neotica.neoverse.legacy.feature.auth.data.SessionManager;
import id.neotica.neoverse.legacy.feature.chat.data.ChatRepository;
import id.neotica.neoverse.legacy.feature.chat.data.ChatRepositoryImpl;
import id.neotica.neoverse.legacy.feature.chat.data.RealtimeClient;
import id.neotica.neoverse.legacy.feature.chat.data.RealtimeClientImpl;
import id.neotica.neoverse.legacy.feature.friends.data.FriendRepository;
import id.neotica.neoverse.legacy.feature.friends.data.FriendRepositoryImpl;
import id.neotica.neoverse.legacy.network.ApiHttpClient;
import id.neotica.neoverse.legacy.utils.AuthManager;

/**
 * Manual dependency container kept for the lifetime of the process.
 */
public final class AppContainer {

    private static AppContainer instance;

    public final AuthManager authManager;
    public final AuthRepository authRepository;
    public final SessionManager sessionManager;
    public final ChatRepository chatRepository;
    public final FriendRepository friendRepository;
    public final RealtimeClient realtimeClient;

    private AppContainer(Context context) {
        Context appContext = context.getApplicationContext();
        authManager = new AuthManager(appContext);
        ApiHttpClient http = new ApiHttpClient();
        authRepository = new AuthRepositoryImpl(http);
        sessionManager = new SessionManager(authManager, authRepository);
        chatRepository = new ChatRepositoryImpl(http, sessionManager);
        friendRepository = new FriendRepositoryImpl(http, sessionManager);
        realtimeClient = new RealtimeClientImpl(sessionManager);
    }

    public static synchronized AppContainer get(Context context) {
        if (instance == null) {
            instance = new AppContainer(context);
        }
        return instance;
    }
}
