package id.neotica.neoverse.legacy.network;

public interface ResultCallback<T> {
    void onResult(ApiResult<T> result);
}
