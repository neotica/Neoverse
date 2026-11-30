package id.neotica.neoverse.legacy.utils;

/**
 * Standard Base64 encoder (no android.util.Base64, which is unavailable on API 3).
 */
public final class Base64Codec {

    private static final char[] ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();

    private Base64Codec() {
    }

    public static String encode(byte[] data) {
        if (data == null) {
            return "";
        }
        StringBuilder out = new StringBuilder((data.length + 2) / 3 * 4);
        int i = 0;
        while (i < data.length) {
            int b0 = data[i++] & 0xff;
            int b1 = i < data.length ? data[i++] & 0xff : -1;
            int b2 = i < data.length ? data[i++] & 0xff : -1;

            out.append(ALPHABET[b0 >> 2]);
            if (b1 < 0) {
                out.append(ALPHABET[(b0 & 0x03) << 4]);
                out.append("==");
                break;
            }
            out.append(ALPHABET[((b0 & 0x03) << 4) | (b1 >> 4)]);
            if (b2 < 0) {
                out.append(ALPHABET[(b1 & 0x0f) << 2]);
                out.append('=');
                break;
            }
            out.append(ALPHABET[((b1 & 0x0f) << 2) | (b2 >> 6)]);
            out.append(ALPHABET[b2 & 0x3f]);
        }
        return out.toString();
    }
}
