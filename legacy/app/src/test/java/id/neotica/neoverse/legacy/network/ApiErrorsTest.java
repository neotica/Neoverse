package id.neotica.neoverse.legacy.network;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ApiErrorsTest {

    @Test
    public void message_mapsNuskCodes() {
        RawHttpResponse response = new RawHttpResponse(404,
                "{\"code\":\"USER_NOT_FOUND\",\"message\":\"nope\"}", null);
        assertEquals("User not found.", ApiErrors.message(response, "fallback"));

        response = new RawHttpResponse(400,
                "{\"code\":\"SELF_CONVERSATION\",\"message\":\"self\"}", null);
        assertEquals("You cannot chat with yourself.", ApiErrors.message(response, "fallback"));

        response = new RawHttpResponse(429,
                "{\"code\":\"RATE_LIMITED\",\"message\":\"slow\"}", null);
        assertEquals("Too many requests. Try again later.",
                ApiErrors.message(response, "fallback"));
    }

    @Test
    public void message_mapsNetworkAndStatusFallbacks() {
        assertEquals("Unable to connect. Check your internet.",
                ApiErrors.message(RawHttpResponse.networkError("timeout"), "fallback"));
        assertEquals("Server error. Try again later.",
                ApiErrors.message(new RawHttpResponse(500, "", null), "fallback"));
        assertEquals("Session expired. Please sign in again.",
                ApiErrors.message(new RawHttpResponse(401, "", null), "fallback"));
        assertEquals("fallback",
                ApiErrors.message(new RawHttpResponse(400, "", null), "fallback"));
    }

    @Test
    public void message_prefersPlainMessage() {
        RawHttpResponse response = new RawHttpResponse(400,
                "{\"message\":\"Something specific\"}", null);
        assertEquals("Something specific", ApiErrors.message(response, "fallback"));
    }
}
