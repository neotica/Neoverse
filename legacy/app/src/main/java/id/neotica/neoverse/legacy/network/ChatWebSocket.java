package id.neotica.neoverse.legacy.network;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.net.ssl.SSLSocketFactory;

import id.neotica.neoverse.legacy.utils.Base64Codec;

/**
 * Minimal RFC 6455 client. It only needs to read server text/control frames;
 * outbound frames are limited to pong and close.
 */
public class ChatWebSocket {

    public interface Listener {
        void onOpen();

        void onText(String text);

        void onClosed(int code, String reason);

        void onError(Exception error);
    }

    private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int MAX_PAYLOAD_BYTES = 1024 * 1024;

    private final SecureRandom random = new SecureRandom();
    private volatile boolean closed;
    private volatile int closeCode;
    private volatile String closeReason = "";
    private volatile int httpStatus;

    private Socket socket;
    private InputStream input;
    private OutputStream output;

    public int getCloseCode() {
        return closeCode;
    }

    public String getCloseReason() {
        return closeReason;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public void connect(String urlString, String bearerToken) throws Exception {
        URI uri = new URI(urlString);
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.US);
        boolean secure = "wss".equals(scheme);
        if (!secure && !"ws".equals(scheme)) {
            throw new IOException("Unsupported WebSocket scheme");
        }
        String host = uri.getHost();
        if (host == null || host.length() == 0) {
            throw new IOException("Invalid WebSocket URL");
        }
        int port = uri.getPort();
        if (port <= 0) {
            port = secure ? 443 : 80;
        }

        if (secure) {
            socket = SSLSocketFactory.getDefault().createSocket();
        } else {
            socket = new Socket();
        }
        socket.connect(new InetSocketAddress(host, port), 15000);
        socket.setSoTimeout(45000);
        try {
            socket.setTcpNoDelay(true);
        } catch (Exception ignored) {
        }

        input = socket.getInputStream();
        output = socket.getOutputStream();

        byte[] nonce = new byte[16];
        random.nextBytes(nonce);
        String key = Base64Codec.encode(nonce);
        String expectedAccept = Base64Codec.encode(sha1((key + WS_GUID).getBytes("UTF-8")));

        String path = uri.getRawPath();
        if (path == null || path.length() == 0) {
            path = "/";
        }
        String query = uri.getRawQuery();
        if (query != null && query.length() > 0) {
            path += "?" + query;
        }

        StringBuilder request = new StringBuilder();
        request.append("GET ").append(path).append(" HTTP/1.1\r\n");
        request.append("Host: ").append(host);
        if ((secure && port != 443) || (!secure && port != 80)) {
            request.append(":").append(port);
        }
        request.append("\r\n");
        request.append("Upgrade: websocket\r\n");
        request.append("Connection: Upgrade\r\n");
        request.append("Sec-WebSocket-Key: ").append(key).append("\r\n");
        request.append("Sec-WebSocket-Version: 13\r\n");
        if (bearerToken != null && bearerToken.length() > 0) {
            request.append("Authorization: Bearer ").append(bearerToken).append("\r\n");
        }
        request.append("\r\n");

        output.write(request.toString().getBytes("UTF-8"));
        output.flush();

        Map<String, String> headers = readHandshakeHeaders();
        String statusLine = headers.get(":status");
        if (statusLine == null || !statusLine.contains("101")) {
            httpStatus = parseStatusCode(statusLine);
            throw new IOException("WebSocket upgrade failed: " + statusLine);
        }
        String accept = headers.get("sec-websocket-accept");
        if (accept != null && !accept.equals(expectedAccept)) {
            throw new IOException("Invalid WebSocket accept key");
        }
    }

    public void readLoop(Listener listener) throws Exception {
        ByteArrayOutputStream fragmented = new ByteArrayOutputStream();
        int fragmentedOpcode = -1;
        InputStream stream = input;

        while (!closed) {
            int b0 = stream.read();
            if (b0 < 0) {
                break;
            }
            int b1 = readRequired(stream);
            boolean fin = (b0 & 0x80) != 0;
            int opcode = b0 & 0x0f;
            boolean masked = (b1 & 0x80) != 0;
            long length = b1 & 0x7f;

            if (length == 126) {
                length = ((long) readRequired(stream) << 8) | readRequired(stream);
            } else if (length == 127) {
                length = 0;
                for (int i = 0; i < 8; i++) {
                    length = (length << 8) | readRequired(stream);
                }
            }
            if (length < 0 || length > MAX_PAYLOAD_BYTES) {
                throw new IOException("WebSocket frame too large");
            }

            byte[] mask = null;
            if (masked) {
                mask = new byte[4];
                readFully(stream, mask, 0, 4);
            }
            byte[] payload = new byte[(int) length];
            readFully(stream, payload, 0, payload.length);
            if (mask != null) {
                for (int i = 0; i < payload.length; i++) {
                    payload[i] = (byte) (payload[i] ^ mask[i % 4]);
                }
            }

            if (opcode == 0x8) {
                closeCode = payload.length >= 2
                        ? (((payload[0] & 0xff) << 8) | (payload[1] & 0xff))
                        : 0;
                closeReason = payload.length > 2
                        ? new String(payload, 2, payload.length - 2, "UTF-8")
                        : "";
                closed = true;
                listener.onClosed(closeCode, closeReason);
                closeSocket();
                return;
            }
            if (opcode == 0x9) {
                sendFrame(0xA, payload);
                continue;
            }
            if (opcode == 0xA) {
                continue;
            }

            if (opcode == 0x0) {
                fragmented.write(payload);
                if (fin) {
                    if (fragmentedOpcode == 0x1) {
                        listener.onText(new String(fragmented.toByteArray(), "UTF-8"));
                    }
                    fragmented.reset();
                    fragmentedOpcode = -1;
                }
            } else if (opcode == 0x1 || opcode == 0x2) {
                if (fin) {
                    if (opcode == 0x1) {
                        listener.onText(new String(payload, "UTF-8"));
                    }
                } else {
                    fragmented.reset();
                    fragmented.write(payload);
                    fragmentedOpcode = opcode;
                }
            }
        }
    }

    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            byte[] reason = "bye".getBytes("UTF-8");
            byte[] payload = new byte[2 + reason.length];
            payload[0] = 0x03;
            payload[1] = (byte) 0xE8;
            System.arraycopy(reason, 0, payload, 2, reason.length);
            sendFrame(0x8, payload);
        } catch (Exception ignored) {
        }
        closeSocket();
    }

    private Map<String, String> readHandshakeHeaders() throws Exception {
        Map<String, String> headers = new HashMap<String, String>();
        StringBuilder line = new StringBuilder();
        boolean firstLine = true;
        while (true) {
            int current = input.read();
            if (current < 0) {
                throw new IOException("Connection closed during handshake");
            }
            if (current == '\r') {
                continue;
            }
            if (current == '\n') {
                String value = line.toString();
                if (value.length() == 0) {
                    break;
                }
                if (firstLine) {
                    headers.put(":status", value);
                    firstLine = false;
                } else {
                    int colon = value.indexOf(':');
                    if (colon > 0) {
                        headers.put(
                                value.substring(0, colon).trim().toLowerCase(Locale.US),
                                value.substring(colon + 1).trim()
                        );
                    }
                }
                line.setLength(0);
                continue;
            }
            line.append((char) current);
        }
        return headers;
    }

    private int parseStatusCode(String statusLine) {
        if (statusLine == null) {
            return 0;
        }
        String[] parts = statusLine.split(" ");
        if (parts.length < 2) {
            return 0;
        }
        try {
            return Integer.parseInt(parts[1]);
        } catch (Exception e) {
            return 0;
        }
    }

    private void sendFrame(int opcode, byte[] payload) throws IOException {
        OutputStream stream = output;
        if (stream == null) {
            return;
        }
        synchronized (stream) {
            ByteArrayOutputStream frame = new ByteArrayOutputStream();
            frame.write(0x80 | opcode);

            int length = payload.length;
            if (length <= 125) {
                frame.write(0x80 | length);
            } else if (length <= 65535) {
                frame.write(0x80 | 126);
                frame.write((length >> 8) & 0xff);
                frame.write(length & 0xff);
            } else {
                frame.write(0x80 | 127);
                for (int i = 7; i >= 0; i--) {
                    frame.write((int) (((long) length >> (8 * i)) & 0xff));
                }
            }

            byte[] mask = new byte[4];
            random.nextBytes(mask);
            frame.write(mask, 0, 4);
            for (int i = 0; i < payload.length; i++) {
                frame.write(payload[i] ^ mask[i % 4]);
            }

            byte[] bytes = frame.toByteArray();
            stream.write(bytes);
            stream.flush();
        }
    }

    private int readRequired(InputStream stream) throws IOException {
        int value = stream.read();
        if (value < 0) {
            throw new IOException("Unexpected end of stream");
        }
        return value;
    }

    private void readFully(InputStream stream, byte[] buffer, int offset, int length)
            throws IOException {
        int read = 0;
        while (read < length) {
            int count = stream.read(buffer, offset + read, length - read);
            if (count < 0) {
                throw new IOException("Unexpected end of stream");
            }
            read += count;
        }
    }

    private void closeSocket() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (Exception ignored) {
        }
        socket = null;
        input = null;
        output = null;
    }

    private byte[] sha1(byte[] data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        return digest.digest(data);
    }
}
