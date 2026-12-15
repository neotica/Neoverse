package id.neotica.neoverse.legacy;

import android.app.Application;

import id.neotica.neoverse.legacy.utils.CrashCatcher;
import id.neotica.neoverse.legacy.utils.NeoticaOsAccountSync;

public class NeoverseLegacyApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        CrashCatcher.init(this);
        NeoticaOsAccountSync.bootstrapIfNeeded(this);
    }
}
