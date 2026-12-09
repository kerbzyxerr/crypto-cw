package io.senka.monopop;

import android.app.Application;
import android.app.WallpaperManager;
import android.os.Handler;
import android.os.Looper;

/** Watches wallpaper colors while the app process is alive; broadcasts cover inactive periods. */
public final class MonoPopApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        try {
            getSystemService(WallpaperManager.class).addOnColorsChangedListener((colors, which) -> {
                if ((which & WallpaperManager.FLAG_SYSTEM) != 0)
                    new Thread(() -> HarmonyEngine.refreshIfChanged(getApplicationContext()), "wallpaper-widgets").start();
            }, new Handler(Looper.getMainLooper()));
        } catch (RuntimeException ignored) { /* Wallpaper colors are unavailable; Design uses its fallback. */ }
    }
}
