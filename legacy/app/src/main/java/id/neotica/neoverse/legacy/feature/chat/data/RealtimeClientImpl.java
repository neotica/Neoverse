package id.neotica.neoverse.legacy.feature.chat.data;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import id.neotica.neoverse.legacy.BuildConfig;
import id.neotica.neoverse.legacy.feature.auth.data.SessionManager;
import id.neotica.neoverse.legacy.model.ChatMessage;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.network.ChatWebSocket;

/**
 * Owns the WebSocket reconnect loop and dispatches parsed events to the UI.
 */
public class RealtimeClientImpl implements RealtimeClient {

    private final SessionManager sessionManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object socketLock = new Object();

    private volatile Listener listener;
    private volatile boolean running;
    private volatile boolean connected;
    private volatile ChatWebSocket socket;
    private volatile int generation;
    private Thread worker;

    public RealtimeClientImpl(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @Override
    public void connect(Listener newListener) {
        synchronized (this) {
            listener = newListener;
            if (running) {
                return;
            }
            running = true;
            final int myGeneration = ++generation;
            worker = new Thread(new Runnable() {
                @Override
                public void run() {
                    connectLoop(myGeneration);
                }
            }, "NeoverseLegacyChatSocket");
            worker.setDaemon(true);
            worker.start();
        }
    }

    @Override
    public void disconnect() {
        synchronized (this) {
            generation++;
            running = false;
            connected = false;
        }
        ChatWebSocket current;
        synchronized (socketLock) {
            current = socket;
            socket = null;
        }
        if (current != null) {
            current.close();
        }
        Thread thread = worker;
        worker = null;
        if (thread != null) {
            thread.interrupt();
        }
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    private void connectLoop(final int myGeneration) {
        long backoff = 1000L;
        while (running && generation == myGeneration) {
            String token = sessionManager.getValidAccessToken();
            if (token == null) {
                if (generation == myGeneration) {
                    postAuthFailure();
                }
                break;
            }

            ChatWebSocket current = new ChatWebSocket();
            int handshakeStatus = 0;
            try {
                current.connect(BuildConfig.CHAT_WS_URL, token);
                synchronized (socketLock) {
                    socket = current;
                }
                if (!running || generation != myGeneration) {
                    break;
                }
                connected = true;
                backoff = 1000L;
                postConnected();
                current.readLoop(new ChatWebSocket.Listener() {
                    @Override
                    public void onOpen() {
                    }

                    @Override
                    public void onText(String text) {
                        handleText(text, myGeneration);
                    }

                    @Override
                    public void onClosed(int code, String reason) {
                    }

                    @Override
                    public void onError(Exception error) {
                    }
                });
            } catch (Exception e) {
                handshakeStatus = current.getHttpStatus();
            } finally {
                connected = false;
                synchronized (socketLock) {
                    if (socket == current) {
                        socket = null;
                    }
                }
                current.close();
            }

            if (!running || generation != myGeneration) {
                break;
            }

            int closeCode = current.getCloseCode();
            if (closeCode == 4403) {
                sessionManager.clearSession();
                postAuthFailure();
                break;
            }
            if (closeCode == 4401 || handshakeStatus == 401) {
                if (sessionManager.forceRefreshAccessToken() == null) {
                    postAuthFailure();
                    break;
                }
            }

            postDisconnected();
            if (!sleep(backoff)) {
                break;
            }
            backoff = Math.min(backoff * 2, 30000L);
        }
        if (generation == myGeneration) {
            running = false;
            connected = false;
        }
    }

    private void handleText(String text, int myGeneration) {
        if (generation != myGeneration) {
            return;
        }
        try {
            JSONObject event = new JSONObject(text);
            String type = event.optString("type", "");
            if ("message.created".equals(type)) {
                ChatMessage message = ChatMessage.fromJson(event.optJSONObject("message"));
                if (message != null) {
                    postMessage(message);
                }
            } else if ("conversation.updated".equals(type)) {
                Conversation conversation = Conversation.fromJson(
                        event.optJSONObject("conversation"));
                if (conversation != null) {
                    postConversation(conversation);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private boolean sleep(long millis) {
        try {
            Thread.sleep(millis);
            return running;
        } catch (InterruptedException e) {
            return false;
        }
    }

    private void postConnected() {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                Listener current = listener;
                if (current != null) {
                    current.onConnected();
                }
            }
        });
    }

    private void postDisconnected() {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                Listener current = listener;
                if (current != null) {
                    current.onDisconnected();
                }
            }
        });
    }

    private void postAuthFailure() {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                Listener current = listener;
                if (current != null) {
                    current.onAuthFailure();
                }
            }
        });
    }

    private void postMessage(final ChatMessage message) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                Listener current = listener;
                if (current != null) {
                    current.onMessage(message);
                }
            }
        });
    }

    private void postConversation(final Conversation conversation) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                Listener current = listener;
                if (current != null) {
                    current.onConversationUpdated(conversation);
                }
            }
        });
    }
}
