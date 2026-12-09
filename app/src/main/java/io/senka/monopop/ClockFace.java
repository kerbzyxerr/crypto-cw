package io.senka.monopop;

import android.app.AlarmManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Twelve clock compositions rendered through the production RemoteViews path. */
final class ClockFace {
    static final String[] STYLES = {"Bold", "Offset", "Condensed", "Soft Dial", "Bare Dial", "Cushion",
        "Split", "Outline", "Capsule", "Orbit", "Editorial", "Stack"};
    static final String[] IDS = {"clock.bold","clock.offset","clock.condensed","clock.soft_dial","clock.bare_dial",
        "clock.cushion","clock.split","clock.outline","clock.capsule","clock.orbit","clock.editorial","clock.stack"};
    static final int COMPACT = 0, WIDE = 1, TALL = 2;

    static int composition(int w, int h) {
        return h < 105 ? COMPACT : h > w * .85f ? TALL : WIDE;
    }

    static int selected(Context context, int id) {
        android.content.SharedPreferences prefs = Design.prefs(context);
        String design = WidgetAppearance.resolve(context,"clock",id).designId;
        for(int i=0;i<IDS.length;i++)if(IDS[i].equals(design)){
            if(id<0&&i==0)return Math.floorMod(prefs.getInt("clock_style",0),STYLES.length);
            return i;
        }
        return 0;
    }
    static String stableId(int index){return IDS[Math.floorMod(index,IDS.length)];}

    static RemoteViews build(Context context, int id, int w, int h) {
        int style = selected(context, id);
        Design design = new Design(context, id);
        RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.clock_expressive);
        rv.setImageViewBitmap(R.id.clock_canvas, bitmap(context, design, style, w, h,
            WidgetAppearance.flag(context,"clock",id,"clock_date",true),
            WidgetAppearance.flag(context,"clock",id,"clock_progress",true),
            WidgetAppearance.setting(context,"clock",id,"clock_zone","")));
        Widgets.click(rv, R.id.clock_root, context, id, "clock", "open");
        int[] digital = {R.id.clock_live, R.id.clock_condensed, R.id.clock_editorial,
            R.id.clock_hour, R.id.clock_minute, R.id.clock_split};
        for (int view : digital) rv.setViewVisibility(view, View.GONE);
        boolean analog = style == 3 || style == 4;
        boolean stacked = style == 1 || style == 11;
        boolean split = style == 6;
        int bucket = composition(w, h);
        if (!analog) {
            if (stacked && bucket != COMPACT) {
                rv.setViewVisibility(R.id.clock_hour, View.VISIBLE);
                rv.setViewVisibility(R.id.clock_minute, View.VISIBLE);
                rv.setTextColor(R.id.clock_hour, design.text);
                rv.setTextColor(R.id.clock_minute, style == 1 ? design.accent : design.text);
                float size = Math.min(67, Math.max(34, h * .30f));
                rv.setTextViewTextSize(R.id.clock_hour, 2, size);
                rv.setTextViewTextSize(R.id.clock_minute, 2, size);
                int edge = Design.dp(context, h >= 170 ? 25 : 8);
                rv.setViewPadding(R.id.clock_hour, Design.dp(context, 12), edge, Design.dp(context, 12), 0);
                rv.setViewPadding(R.id.clock_minute, Design.dp(context, 12), 0, Design.dp(context, 12), edge);
                if (style == 1) {
                    rv.setInt(R.id.clock_hour, "setGravity", Gravity.LEFT | Gravity.CENTER_VERTICAL);
                    rv.setInt(R.id.clock_minute, "setGravity", Gravity.RIGHT | Gravity.CENTER_VERTICAL);
                }
            } else if (split && bucket != TALL) {
                rv.setViewVisibility(R.id.clock_split, View.VISIBLE);
                rv.setTextColor(R.id.clock_split_hour, design.text);
                rv.setTextColor(R.id.clock_split_minute, design.text);
                float size = Math.min(54, Math.max(27, w * .20f));
                rv.setTextViewTextSize(R.id.clock_split_hour, 2, size);
                rv.setTextViewTextSize(R.id.clock_split_minute, 2, size);
            } else {
                int view = style == 2 ? R.id.clock_condensed : style == 10 ? R.id.clock_editorial : R.id.clock_live;
                rv.setViewVisibility(view, View.VISIBLE);
                rv.setTextColor(view, design.text);
                float size = Math.min(style == 2 ? 66 : 58, Math.max(27, Math.min(w * .28f, h * .49f)));
                rv.setTextViewTextSize(view, 2, size);
                if (style == 1) rv.setInt(view, "setGravity", Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            }
        }
        return rv;
    }

    static Bitmap bitmap(Context context, Design d, int style, int wd, int hd,
                         boolean showDate, boolean showProgress, String zone) {
        int bw = Math.max(1, Math.min(900, Design.dp(context, wd)));
        int bh = Math.max(1, Math.min(900, Design.dp(context, hd)));
        Bitmap bitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(bw / (float) wd, bh / (float) hd);
        Paint p = new Paint(3);
        int bucket = composition(wd, hd);
        boolean transparent = "transparent".equals(d.backdrop);
        boolean partial = "partial".equals(d.backdrop);
        if (!transparent && !partial) round(canvas, p, 0, 0, wd, hd, Math.min(DesignTokens.RADIUS_LG, hd * .30f), d.surface);
        if (partial) round(canvas, p, 8, hd * .20f, wd - 16, hd * .60f, Math.min(26, hd * .30f), d.raised);
        float cx = wd / 2f, cy = hd / 2f;
        switch (style) {
            case 0: // Bold: a quiet accent bar lets the large live numerals lead.
                round(canvas, p, 12, hd - 13, Math.min(wd * .36f, 84), 4, 2, d.accent);
                break;
            case 1: // Offset: opposing anchors for hour and minute.
                round(canvas, p, wd - 52, 10, 40, 4, 2, d.accent);
                round(canvas, p, 12, hd - 14, 40, 4, 2, d.track);
                break;
            case 2: // Condensed: restrained vertical rails.
                round(canvas, p, 10, 12, 3, hd - 24, 1.5f, d.accent);
                round(canvas, p, wd - 13, 12, 3, hd - 24, 1.5f, d.track);
                break;
            case 3: // Soft Dial: rounded, filled face with tactile hour marks.
                dial(canvas, p, d, cx, cy, Math.min(wd, hd) * .40f, !transparent);
                break;
            case 4: // Bare Dial: hands and fine marks directly on wallpaper.
                dial(canvas, p, d, cx, cy, Math.min(wd, hd) * .40f, false);
                break;
            case 5: // Cushion: a single soft relief beneath the numerals.
                if (!transparent) round(canvas, p, 8, 8, wd - 16, hd - 16, Math.min(34, hd * .38f), d.raised);
                stroke(canvas, p, 10, 10, wd - 10, hd - 10, Math.min(32, hd * .37f), d.track, 1.5f);
                break;
            case 6: // Split: two clearly separated time cells.
                if (!transparent) {
                    round(canvas, p, 9, 9, (wd - 25) / 2f, hd - 18, 19, d.raised);
                    round(canvas, p, wd / 2f + 4, 9, (wd - 25) / 2f, hd - 18, 19, d.raised);
                }
                break;
            case 7: // Outline: open perimeter, no solid inset.
                stroke(canvas, p, 8, 8, wd - 8, hd - 8, Math.min(28, hd * .3f), d.accent, 2);
                break;
            case 8: // Capsule: one elongated pill.
                if (!transparent) round(canvas, p, 9, hd * .19f, wd - 18, hd * .62f, hd * .31f, d.raised);
                break;
            case 9: // Orbit: off-axis orbital arc and dot.
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2); p.setColor(d.accent);
                canvas.drawArc(new RectF(9, 9, wd - 9, hd - 9), 205, 260, false, p);
                p.setStyle(Paint.Style.FILL); p.setColor(d.accent);
                canvas.drawCircle(wd - 13, cy, 4, p);
                break;
            case 10: // Editorial: typographic rule and generous whitespace.
                round(canvas, p, 14, hd - 20, wd - 28, 1.5f, 0, d.secondary);
                break;
            case 11: // Stack: central spine between vertical numbers.
                round(canvas, p, cx - 1, hd * .44f, 2, hd * .12f, 1, d.accent);
                break;
        }
        if (showDate && hd >= 115 && style != 3 && style != 4) {
            String date = new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(new Date());
            label(canvas, p, date, 15, 23, 12, d.secondary, wd - 30);
        }
        if (showProgress && hd >= 135 && style != 3 && style != 4) {
            Calendar now = Calendar.getInstance();
            float fraction = (now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)) / 1440f;
            round(canvas, p, 14, hd - 17, wd - 28, 3, 1.5f, d.track);
            round(canvas, p, 14, hd - 17, (wd - 28) * fraction, 3, 1.5f, d.accent);
        }
        if (zone != null && !zone.isEmpty() && hd >= 170 && wd >= 200) {
            TimeZone tz = TimeZone.getTimeZone(zone);
            String name = tz.getID();
            String time = new SimpleDateFormat("HH:mm", Locale.getDefault()) {{ setTimeZone(tz); }}.format(new Date());
            label(canvas, p, name + "  " + time, 15, hd - 30, 11, d.secondary, wd - 30);
        } else if (hd >= 170 && wd >= 200) {
            try {
                AlarmManager.AlarmClockInfo alarm = context.getSystemService(AlarmManager.class).getNextAlarmClock();
                if (alarm != null) {
                    String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(alarm.getTriggerTime()));
                    label(canvas, p, "⏰  " + time, 15, hd - 30, 11, d.secondary, wd - 30);
                }
            } catch (RuntimeException ignored) { }
        }
        return bitmap;
    }

    private static void dial(Canvas c, Paint p, Design d, float cx, float cy, float r, boolean soft) {
        if (soft) round(c, p, cx - r, cy - r, r * 2, r * 2, r * .60f, d.raised);
        Calendar now = Calendar.getInstance();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * i / 6 - Math.PI / 2;
            float x = cx + (float) Math.cos(a) * r * .82f, y = cy + (float) Math.sin(a) * r * .82f;
            p.setColor(i % 3 == 0 ? d.accent : d.secondary);
            c.drawCircle(x, y, i % 3 == 0 ? 2.5f : 1.2f, p);
        }
        float hour = now.get(Calendar.HOUR) + now.get(Calendar.MINUTE) / 60f;
        hand(c, p, cx, cy, (float) (hour * Math.PI / 6 - Math.PI / 2), r * .49f, 5, d.text);
        hand(c, p, cx, cy, (float) (now.get(Calendar.MINUTE) * Math.PI / 30 - Math.PI / 2), r * .69f, 3, d.accent);
        p.setColor(d.accent); c.drawCircle(cx, cy, 4, p);
    }

    private static void hand(Canvas c, Paint p, float x, float y, float angle, float length, float width, int color) {
        p.setColor(color); p.setStrokeWidth(width); p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x, y, x + (float) Math.cos(angle) * length, y + (float) Math.sin(angle) * length, p);
    }

    private static void round(Canvas c, Paint p, float x, float y, float w, float h, float radius, int color) {
        if (w <= 0 || h <= 0) return;
        p.setStyle(Paint.Style.FILL); p.setColor(color);
        c.drawRoundRect(x, y, x + w, y + h, radius, radius, p);
    }

    private static void stroke(Canvas c, Paint p, float l, float t, float r, float b, float radius, int color, float width) {
        p.setColor(color); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width);
        c.drawRoundRect(l, t, r, b, radius, radius, p); p.setStyle(Paint.Style.FILL);
    }

    private static void label(Canvas c, Paint p, String value, float x, float y, float size, int color, float maxWidth) {
        p.setColor(color); p.setTextSize(size); p.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        while (value.length() > 1 && p.measureText(value) > maxWidth) value = value.substring(0, value.length() - 2) + "…";
        c.drawText(value, x, y, p);
    }
}
