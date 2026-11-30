package id.neotica.neoverse.legacy.network;

import android.app.ProgressDialog;
import android.content.Context;
import android.os.AsyncTask;

/**
 * Runs a synchronous repository call off the main thread and delivers the
 * result on the main thread.
 */
public class AsyncCall<T> extends AsyncTask<Void, Void, ApiResult<T>> {

    public interface Work<T> {
        ApiResult<T> run();
    }

    private final Context context;
    private final String loadingMessage;
    private final Work<T> work;
    private final ResultCallback<T> callback;
    private ProgressDialog dialog;

    public AsyncCall(Context context, String loadingMessage, Work<T> work,
                     ResultCallback<T> callback) {
        this.context = context;
        this.loadingMessage = loadingMessage;
        this.work = work;
        this.callback = callback;
    }

    @Override
    protected void onPreExecute() {
        super.onPreExecute();
        if (loadingMessage == null || context == null) {
            return;
        }
        try {
            dialog = ProgressDialog.show(context, "", loadingMessage, true);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected ApiResult<T> doInBackground(Void... params) {
        try {
            return work.run();
        } catch (Throwable t) {
            return ApiResult.error(t.getMessage() == null ? "Unexpected error" : t.getMessage());
        }
    }

    @Override
    protected void onPostExecute(ApiResult<T> result) {
        super.onPostExecute(result);
        try {
            if (dialog != null && dialog.isShowing()) {
                dialog.dismiss();
            }
        } catch (Throwable ignored) {
        }
        if (!isCancelled()) {
            callback.onResult(result);
        }
    }
}
