package id.neotica.neoverse.legacy.network;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.MessageDigest;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import id.neotica.neoverse.legacy.utils.Base64Codec;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ChatWebSocketTest {

    @Test
    public void handshake_readsTextAndCloseFrames() throws Exception {
        final ServerSocket serverSocket = new ServerSocket(0);
        final AtomicReference<String> request = new AtomicReference<String>();
        final AtomicReference<Throwable> serverError = new AtomicReference<Throwable>();

        Thread server = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Socket socket = serverSocket.accept();
                    InputStream in = socket.getInputStream();
                    OutputStream out = socket.getOutputStream();

                    String handshake = readHandshake(in);
                    request.set(handshake);
                    String key = headerValue(handshake, "Sec-WebSocket-Key");
                    String accept = Base64Codec.encode(sha1(
                            key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"));

                    String response = "HTTP/1.1 101 Switching Protocols\r\n"
                            + "Upgrade: websocket\r\n"
                            + "Connection: Upgrade\r\n"
                            + "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";
                    out.write(response.getBytes("UTF-8"));
                    out.flush();

                    writeFrame(out, 0x1, "hello".getBytes("UTF-8"));
                    writeFrame(out, 0x8, new byte[]{0x03, (byte) 0xE8});
                    out.flush();
                    socket.close();
                } catch (Throwable t) {
                    serverError.set(t);
                } finally {
                    try {
                        serverSocket.close();
                    } catch (Exception ignored) {
                    }
                }
            }
        }, "legacy-websocket-test-server");
        server.start();

        ChatWebSocket webSocket = new ChatWebSocket();
        webSocket.connect("ws://127.0.0.1:" + serverSocket.getLocalPort() + "/ws", "test-token");

        final CountDownLatch closed = new CountDownLatch(1);
        final AtomicReference<String> text = new AtomicReference<String>();
        webSocket.readLoop(new ChatWebSocket.Listener() {
            @Override
            public void onOpen() {
            }

            @Override
            public void onText(String value) {
                text.set(value);
            }

            @Override
            public void onClosed(int code, String reason) {
                closed.countDown();
            }

            @Override
            public void onError(Exception error) {
            }
        });

        assertTrue(closed.await(5, TimeUnit.SECONDS));
        server.join(5000);
        if (serverError.get() != null) {
            throw new AssertionError(serverError.get());
        }
        assertEquals("hello", text.get());
        assertEquals(1000, webSocket.getCloseCode());
        assertTrue(request.get().contains("Authorization: Bearer test-token"));
    }

    private static String readHandshake(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int previous = -1;
        int current;
        while ((current = in.read()) >= 0) {
            out.write(current);
            String value = out.toString("UTF-8");
            if (value.endsWith("\r\n\r\n")) {
                return value;
            }
            previous = current;
        }
        throw new IllegalStateException("Handshake closed");
    }

    private static String headerValue(String handshake, String name) {
        String[] lines = handshake.split("\r\n");
        for (int i = 0; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon > 0 && lines[i].substring(0, colon).trim().equalsIgnoreCase(name)) {
                return lines[i].substring(colon + 1).trim();
            }
        }
        return "";
    }

    private static void writeFrame(OutputStream out, int opcode, byte[] payload)
            throws Exception {
        out.write(0x80 | opcode);
        out.write(payload.length);
        out.write(payload);
    }

    private static byte[] sha1(String value) throws Exception {
        return MessageDigest.getInstance("SHA-1").digest(value.getBytes("UTF-8"));
    }
}
