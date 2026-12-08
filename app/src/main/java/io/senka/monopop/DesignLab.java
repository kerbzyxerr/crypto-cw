package io.senka.monopop;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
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
        String key = getIntent().getStringExtra("widget");
        if (Widgets.index(key) < 0) key = "clock";
        String mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = "Graphite";
        String scenario = getIntent().getStringExtra("scenario");
        if (scenario == null) scenario = "sample";
        // Gallery data lives in an isolated preference file and context.
        Context preview = new LabContext(this, mode, scenario);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xff151517);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(16, 16, 16, 24);
        scroll.addView(list);
        for (int i = 0; i < SIZES.length; i++) {
            TextView label = new TextView(this);
            label.setText(Widgets.LABELS[Widgets.index(key)] + "  " + SIZE_LABELS[i] + "  " + mode + "  " + scenario);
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
    }

    private static final class LabContext extends android.content.ContextWrapper {
        private final android.content.SharedPreferences preferences;
        LabContext(Context base, String mode, String scenario) {
            super(base);
            preferences = new LabPreferences(base.getSharedPreferences("design-lab", MODE_PRIVATE), mode, scenario);
        }
        @Override public android.content.SharedPreferences getSharedPreferences(String name, int mode) {
            return "monopop".equals(name) ? preferences : super.getSharedPreferences(name, mode);
        }
    }

    private static final class LabPreferences implements android.content.SharedPreferences {
        private final android.content.SharedPreferences base;
        private final String mode, scenario;
        LabPreferences(android.content.SharedPreferences base, String mode, String scenario) {
            this.base = base; this.mode = mode; this.scenario = scenario;
        }
        @Override public String getString(String key, String fallback) {
            if ("mode".equals(key)) return mode;
            if ("theme".equals(key)) return "light".equals(scenario) ? "light" : "dark";
            if ("note".equals(key)) return "empty".equals(scenario) ? "" : "long".equals(scenario) ? "Очень длинная строка для проверки усечения текста виджета MonoPop" : "Идеи на неделю";
            if ("weather_value".equals(key)) return "boundary".equals(scenario) ? "−99°" : "−3°";
            if ("weather_desc".equals(key)) return "Облачно";
            if ("shortcut_name".equals(key) || key.startsWith("shortcut_name_")) return "long".equals(scenario) ? "Очень длинное название приложения" : "Приложение";
            return base.getString(key, fallback);
        }
        @Override public int getInt(String key, int fallback) {
            if ("counter".equals(key)) return "boundary".equals(scenario) ? Integer.MAX_VALUE : "empty".equals(scenario) ? 0 : 12;
            if ("water".equals(key)) return "boundary".equals(scenario) ? 2000 : "empty".equals(scenario) ? 0 : 1250;
            if ("accent".equals(key)) return Color.parseColor(Design.PALETTES[0]);
            return base.getInt(key, fallback);
        }
        @Override public long getLong(String key, long fallback) { return base.getLong(key, fallback); }
        @Override public boolean getBoolean(String key, boolean fallback) { return base.getBoolean(key, fallback); }
        @Override public float getFloat(String key, float fallback) { return base.getFloat(key, fallback); }
        @Override public boolean contains(String key) { return base.contains(key); }
        @Override public java.util.Map<String, ?> getAll() { return base.getAll(); }
        @Override public java.util.Set<String> getStringSet(String key, java.util.Set<String> fallback) { return base.getStringSet(key, fallback); }
        @Override public Editor edit() { throw new UnsupportedOperationException("Gallery data is read-only"); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) { base.registerOnSharedPreferenceChangeListener(listener); }
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) { base.unregisterOnSharedPreferenceChangeListener(listener); }
    }
}
