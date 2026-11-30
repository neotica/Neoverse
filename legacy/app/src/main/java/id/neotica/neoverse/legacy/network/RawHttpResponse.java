package id.neotica.neoverse.legacy.network;

/**
 * Raw HTTP response used by the synchronous client.
 */
public class RawHttpResponse {

    public final int statusCode;
    public final String body;
    public final String networkError;

    public RawHttpResponse(int statusCode, String body, String networkError) {
        this.statusCode = statusCode;
        this.body = body;
        this.networkError = networkError;
    }

    public boolean isSuccess() {
        return networkError == null && statusCode >= 200 && statusCode <= 299;
    }

    public static RawHttpResponse networkError(String message) {
        return new RawHttpResponse(0, null, message);
    }
}
