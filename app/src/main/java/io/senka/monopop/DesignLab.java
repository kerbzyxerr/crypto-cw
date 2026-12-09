package io.senka.monopop;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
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
        String surface = getIntent().getStringExtra("surface");
        if (surface == null) surface = "solid";
        int opacity = getIntent().getIntExtra("opacity", 100);
        String background = getIntent().getStringExtra("background");
        if (background == null) background = "dark";
        final String backdrop = background;
        // Gallery data lives in an isolated preference file and context.
        Context preview = new LabContext(this, mode, scenario, style, surface, opacity);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor("light".equals(background) ? 0xfff3f4f6 : "color".equals(background) ? 0xffb3becf : 0xff151517);
        LinearLayout list = new LinearLayout(this);
        org.json.JSONArray plans = new org.json.JSONArray();
        org.json.JSONArray validations = new org.json.JSONArray();
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(16, 16, 16, 24);
        scroll.addView(list);
        for (int i = 0; i < SIZES.length; i++) {
            TextView label = new TextView(this);
            label.setText(Widgets.LABELS[Widgets.index(key)] + "  " + SIZE_LABELS[i] + "  " + mode + "  " + scenario + ("clock".equals(key) ? "  " + ClockFace.STYLES[Math.floorMod(style, ClockFace.STYLES.length)] : ""));
            label.setTextColor("light".equals(background) ? Color.BLACK : Color.WHITE);
            label.setTextSize(15);
            list.addView(label);
            FrameLayout host = new FrameLayout(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                Design.dp(this, SIZES[i][0]), Design.dp(this, SIZES[i][1]));
            params.topMargin = Design.dp(this, 8);
            params.bottomMargin = Design.dp(this, 20);
            list.addView(host, params);
            try {
                RenderPlan plan=CorePipeline.supports(key)?CorePipeline.plan(preview,-1,key,SIZES[i][0],SIZES[i][1]):null;
                if(plan!=null){plans.put(plan.json());validations.put(new org.json.JSONArray(LayoutValidator.validate(plan,null)));}
                View widget = Widgets.build(preview, -1, key, SIZES[i][0], SIZES[i][1]).apply(this, host);
                host.addView(widget, new FrameLayout.LayoutParams(-1, -1));
                if(plan!=null&&getIntent().getBooleanExtra("debug_overlay",false))host.addView(new BoundsOverlay(this,plan),new FrameLayout.LayoutParams(-1,-1));
            } catch (Exception error) {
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
                    if("alpha".equals(backdrop))canvas.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);
                    else if("checker".equals(backdrop)){
                        canvas.drawColor(0xffeeeeee);
                        Paint squares=new Paint();squares.setColor(0xffbbbbbb);int side=Design.dp(this,16);
                        for(int y=0;y<bitmap.getHeight();y+=side)for(int x=0;x<width;x+=side)
                            if(((x/side)+(y/side))%2==0)canvas.drawRect(x,y,x+side,y+side,squares);
                    }else canvas.drawColor("light".equals(backdrop)?0xfff3f4f6:"color".equals(backdrop)?0xffb3becf:0xff151517);
                    gallery.draw(canvas);
                    java.io.File directory = getExternalFilesDir(null);
                    java.io.File pending = new java.io.File(directory, "design-lab.tmp");
                    java.io.File file = new java.io.File(directory, "design-lab.png");
                    try (java.io.FileOutputStream stream = new java.io.FileOutputStream(pending)) {
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new java.io.IOException("PNG export failed");
                    }
                    writeDiagnostic(directory,"render-plan.json",new org.json.JSONObject().put("plans",plans).toString());
                    writeDiagnostic(directory,"validation.json",new org.json.JSONObject().put("errors",validations).toString());
                    DesignTokens t=new Design(preview,-1,getIntent().getStringExtra("widget") == null ? "clock" : getIntent().getStringExtra("widget")).tokens;
                    writeDiagnostic(directory,"tokens.json",new org.json.JSONObject().put("surface",t.surface).put("primary",t.accent)
                        .put("textPrimary",t.text).put("secondary",t.secondary).put("outline",t.outline).toString());
                    if (!pending.renameTo(file)) throw new java.io.IOException("PNG rename failed");
                    bitmap.recycle();
                } catch (Exception error) {
                    android.util.Log.e("DesignLab", "Gallery export failed", error);
                }
            });
        }
    }

    private static void writeDiagnostic(java.io.File directory,String name,String value) throws java.io.IOException {
        java.io.File pending=new java.io.File(directory,name+".tmp"),finalFile=new java.io.File(directory,name);
        try(java.io.FileOutputStream out=new java.io.FileOutputStream(pending)){out.write(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
        if(!pending.renameTo(finalFile))throw new java.io.IOException("Diagnostic rename failed: "+name);
    }
    static String scenario(Context c){return c instanceof LabContext?((LabContext)c).scenario:null;}
    static String fixtureText(Context c,String field){
        String s=scenario(c);if(s==null)return "";
        if("musicTitle".equals(field))return "empty".equals(s)||"permission_missing".equals(s)?"":
            "long".equals(s)?"Очень длинное название музыкальной композиции MonoPop":"Последний трек";
        if("musicArtist".equals(field))return "long".equals(s)?"Очень длинное имя исполнителя":"Исполнитель";
        return "";
    }
    private static final class BoundsOverlay extends View {
        final RenderPlan plan;final Paint paint=new Paint(3);
        BoundsOverlay(Context c,RenderPlan p){super(c);plan=p;setClickable(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas canvas){float sx=getWidth()/plan.width,sy=getHeight()/plan.height;
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1);
            for(RenderPlan.Element e:plan.elements){paint.setColor(e.actionId==null?0xff00c8ff:0xffffb000);
                canvas.drawRect(e.x*sx,e.y*sy,(e.x+e.w)*sx,(e.y+e.h)*sy,paint);}
            paint.setStyle(Paint.Style.FILL);
        }
    }

    static final class LabContext extends android.content.ContextWrapper {
        private final android.content.SharedPreferences preferences;
        final String scenario;
        LabContext(Context base, String mode, String scenario, int style) {
            this(base,mode,scenario,style,"solid",100);
        }
        LabContext(Context base, String mode, String scenario, int style,String surface,int opacity) {
            super(base);
            this.scenario=scenario;
            preferences = new LabPreferences(mode, scenario, style,surface,opacity);
        }
        @Override public android.content.SharedPreferences getSharedPreferences(String name, int mode) {
            return "monopop".equals(name) ? preferences : super.getSharedPreferences(name, mode);
        }
    }

    private static final class LabPreferences implements android.content.SharedPreferences {
        private final String mode, scenario,surface; private final int style,opacity;
        LabPreferences(String mode, String scenario, int style,String surface,int opacity) {
            this.mode = mode; this.scenario = scenario; this.style = style;this.surface=surface;this.opacity=opacity;
        }
        @Override public String getString(String key, String fallback) {
            if ("mode".equals(key)) return mode;
            if ("theme".equals(key)) return "light".equals(scenario) ? "light" : "dark";
            if ("surfaceMode".equals(key)) return surface;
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
            if ("outerOpacity".equals(key)||"innerOpacity".equals(key)||"interactiveOpacity".equals(key)) return opacity;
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
