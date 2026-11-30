package id.neotica.neoverse.legacy.network;

/**
 * Result wrapper for synchronous repository and network calls.
 */
public class ApiResult<T> {

    public final T data;
    public final String errorMessage;
    public final int statusCode;

    private ApiResult(T data, String errorMessage, int statusCode) {
        this.data = data;
        this.errorMessage = errorMessage;
        this.statusCode = statusCode;
    }

    public static <T> ApiResult<T> success(T data) {
        return new ApiResult<T>(data, null, 200);
    }

    public static <T> ApiResult<T> success(T data, int statusCode) {
        return new ApiResult<T>(data, null, statusCode);
    }

    public static <T> ApiResult<T> error(String message) {
        return new ApiResult<T>(null, message, 0);
    }

    public static <T> ApiResult<T> error(String message, int statusCode) {
        return new ApiResult<T>(null, message, statusCode);
    }

    public boolean isSuccess() {
        return errorMessage == null;
    }

    public boolean isUnauthorized() {
        return statusCode == 401;
    }
}
