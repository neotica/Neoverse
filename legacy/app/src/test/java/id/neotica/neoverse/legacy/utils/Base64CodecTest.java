package id.neotica.neoverse.legacy.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class Base64CodecTest {

    @Test
    public void encode_empty() {
        assertEquals("", Base64Codec.encode(new byte[0]));
    }

    @Test
    public void encode_knownStrings() {
        assertEquals("aGVsbG8=", Base64Codec.encode("hello".getBytes()));
        assertEquals("Zm9v", Base64Codec.encode("foo".getBytes()));
        assertEquals("Zm9vYg==", Base64Codec.encode("foob".getBytes()));
    }

    @Test
    public void encode_binary() {
        byte[] bytes = new byte[]{(byte) 0xFB, (byte) 0xFF};
        assertEquals("+/8=", Base64Codec.encode(bytes));
    }
}
