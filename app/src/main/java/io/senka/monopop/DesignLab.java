package io.senka.monopop;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Internal gallery. Every card inflates the production RemoteViews for its size. */
public final class DesignLab extends Activity {
    public static final int[][] SIZES = {
        {140, 70}, {210, 70}, {280, 70},
        {140, 140}, {210, 140}, {280, 140},
        {140, 210}, {210, 210}, {280, 210}
    };
    private static final String[] SIZE_LABELS = {
        "2×1", "3×1", "4×1", "2×2", "3×2", "4×2", "2×3", "3×3", "4×3"
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        render();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        render();
    }

    private void render() {
        String key = getIntent().getStringExtra("widget");
        if (Widgets.index(key) < 0) key = "clock";
        String mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = "Graphite";
        String scenario = getIntent().getStringExtra("scenario");
        if (scenario == null) scenario = "sample";
        int style = getIntent().getIntExtra("style", 0);
        // Gallery data lives in an isolated preference file and context.
        Context preview = new LabContext(this, mode, scenario, style);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xff151517);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(16, 16, 16, 24);
        scroll.addView(list);
        for (int i = 0; i < SIZES.length; i++) {
            TextView label = new TextView(this);
            label.setText(Widgets.LABELS[Widgets.index(key)] + "  " + SIZE_LABELS[i] + "  " + mode + "  " + scenario + ("clock".equals(key) ? "  " + ClockFace.STYLES[Math.floorMod(style, ClockFace.STYLES.length)] : ""));
            label.setTextColor(Color.WHITE);
            label.setTextSize(15);
            list.addView(label);
            FrameLayout host = new FrameLayout(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                Design.dp(this, SIZES[i][0]), Design.dp(this, SIZES[i][1]));
            params.topMargin = Design.dp(this, 8);
            params.bottomMargin = Design.dp(this, 20);
            list.addView(host, params);
            try {
                View widget = Widgets.build(preview, -1, key, SIZES[i][0], SIZES[i][1]).apply(this, host);
                host.addView(widget, new FrameLayout.LayoutParams(-1, -1));
            } catch (RuntimeException error) {
                TextView failure = new TextView(this);
                failure.setText(error.toString());
                failure.setTextColor(Color.RED);
                host.addView(failure);
            }
        }
        setContentView(scroll);
        if (getIntent().getBooleanExtra("export", false)) {
            final LinearLayout gallery = list;
            gallery.post(() -> {
                try {
                    int width = getResources().getDisplayMetrics().widthPixels;
                    gallery.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                    gallery.layout(0, 0, width, gallery.getMeasuredHeight());
                    Bitmap bitmap = Bitmap.createBitmap(width, gallery.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
                    Canvas canvas = new Canvas(bitmap);
                    canvas.drawColor(0xff151517);
                    gallery.draw(canvas);
                    java.io.File directory = getExternalFilesDir(null);
                    java.io.File pending = new java.io.File(directory, "design-lab.tmp");
                    java.io.File file = new java.io.File(directory, "design-lab.png");
                    try (java.io.FileOutputStream stream = new java.io.FileOutputStream(pending)) {
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new java.io.IOException("PNG export failed");
                    }
                    if (!pending.renameTo(file)) throw new java.io.IOException("PNG rename failed");
                    bitmap.recycle();
                } catch (Exception error) {
                    android.util.Log.e("DesignLab", "Gallery export failed", error);
                }
            });
        }
    }

    static final class LabContext extends android.content.ContextWrapper {
        private final android.content.SharedPreferences preferences;
        LabContext(Context base, String mode, String scenario, int style) {
            super(base);
            preferences = new LabPreferences(mode, scenario, style);
        }
        @Override public android.content.SharedPreferences getSharedPreferences(String name, int mode) {
            return "monopop".equals(name) ? preferences : super.getSharedPreferences(name, mode);
        }
    }

    private static final class LabPreferences implements android.content.SharedPreferences {
        private final String mode, scenario; private final int style;
        LabPreferences(String mode, String scenario, int style) {
            this.mode = mode; this.scenario = scenario; this.style = style;
        }
        @Override public String getString(String key, String fallback) {
            if ("mode".equals(key)) return mode;
            if ("theme".equals(key)) return "light".equals(scenario) ? "light" : "dark";
            if ("note".equals(key)) return "empty".equals(scenario) ? "" : "long".equals(scenario) ? "Очень длинная строка для проверки усечения текста виджета MonoPop" : "Идеи на неделю";
            if ("tasks".equals(key)) return "empty".equals(scenario) ? "" : "long".equals(scenario) ? "Подготовить очень подробный отчёт о работе приложения\nПрочитать длинную главу документации" : "Подготовить отчёт\nПрочитать главу";
            if ("deadline_name".equals(key)) return "long".equals(scenario) ? "Очень длинное название события MonoPop" : "Событие";
            if ("weather_value".equals(key)) return "boundary".equals(scenario) ? "−99°" : "−3°";
            if ("weather_desc".equals(key)) return "Облачно";
            if ("shortcut_name".equals(key) || key.startsWith("shortcut_name_")) return "long".equals(scenario) ? "Очень длинное название приложения" : "Приложение";
            return fallback;
        }
        @Override public int getInt(String key, int fallback) {
            if (key.startsWith("clock_style")) return style;
            if ("counter".equals(key)) return "boundary".equals(scenario) ? Integer.MAX_VALUE : "empty".equals(scenario) ? 0 : 12;
            if ("water".equals(key)) return "boundary".equals(scenario) ? 2000 : "empty".equals(scenario) ? 0 : 1250;
            if ("accent".equals(key)) return Color.parseColor(Design.PALETTES[0]);
            return fallback;
        }
        @Override public long getLong(String key, long fallback) {
            if ("water_day".equals(key)) return Data.today();
            if ("deadline".equals(key)) return "empty".equals(scenario) ? 0 : System.currentTimeMillis() + ("boundary".equals(scenario) ? 86400000L : 7 * 86400000L);
            if ("focus_left".equals(key)) return "boundary".equals(scenario) ? 0 : 1500000L;
            return fallback;
        }
        @Override public boolean getBoolean(String key, boolean fallback) { return fallback; }
        @Override public float getFloat(String key, float fallback) { return fallback; }
        @Override public boolean contains(String key) { return false; }
        @Override public java.util.Map<String, ?> getAll() { return java.util.Collections.emptyMap(); }
        @Override public java.util.Set<String> getStringSet(String key, java.util.Set<String> fallback) { return fallback; }
        @Override public Editor edit() { throw new UnsupportedOperationException("Gallery data is read-only"); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) { }
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) { }
    }
}
