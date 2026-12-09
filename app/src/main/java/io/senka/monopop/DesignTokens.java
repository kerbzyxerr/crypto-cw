package io.senka.monopop;

import android.graphics.Color;
import me.tatarka.google.material.hct.Hct;

/** Semantic colors and geometry shared by production widget renderers. */
final class DesignTokens {
    static final int SPACE_XS = 4, SPACE_SM = 8, SPACE_MD = 12, SPACE_LG = 16, SPACE_XL = 24;
    static final int RADIUS_SM = 12, RADIUS_MD = 20, RADIUS_LG = 28;
    static final int TYPE_LABEL = 12, TYPE_BODY = 15, TYPE_TITLE = 22, TYPE_DISPLAY = 44;

    final int surface, raised, text, secondary, accent, onAccent, track;
    final boolean light;

    private DesignTokens(int surface, int raised, int text, int secondary, int accent, int onAccent, int track, boolean light) {
        this.surface = surface; this.raised = raised; this.text = text; this.secondary = secondary;
        this.accent = accent; this.onAccent = onAccent; this.track = track; this.light = light;
    }

    static DesignTokens create(int seed, boolean light, String mode, int intensity, String backdrop) {
        double amount = Math.max(0, Math.min(100, intensity)) / 100d;
        boolean graphite = "Graphite".equals(mode);
        Hct source = Hct.fromInt(graphite ? 0xffbfc8d8 : seed);
        double hue = source.getHue();
        // Wallpaper chroma is capped before any tone is generated. High saturation never enters the UI directly.
        double chroma = graphite ? 10 : "Tonal".equals(mode) ? 8 + Math.min(18, source.getChroma()) * amount * .65
            : 8 + Math.min(24, source.getChroma()) * amount;
        double neutral = graphite ? 3 : 2 + 5 * amount;
        int base = tone(hue, neutral, light ? 96 : 12);
        int raised = tone(hue, neutral + 2, light ? 91 : 18);
        int accent = tone(hue, chroma, light ? 38 : 76);
        int text = tone(hue, 2, light ? 10 : 94);
        int secondary = tone(hue, 4, light ? 32 : 76);
        int onAccent = tone(hue, 2, light ? 98 : 12);
        if (contrast(text, base) < 7) text = light ? Color.BLACK : Color.WHITE;
        if (contrast(onAccent, accent) < 4.5) onAccent = light ? Color.WHITE : Color.BLACK;
        int surface = "transparent".equals(backdrop) ? Color.TRANSPARENT : base;
        return new DesignTokens(surface, raised, text, secondary, accent, onAccent,
            tone(hue, neutral + 2, light ? 84 : 30), light);
    }

    static int tone(double hue, double chroma, double tone) {
        return Hct.from(hue, chroma, tone).toInt();
    }

    static double contrast(int a, int b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }

    private static double luminance(int color) {
        double[] rgb = {Color.red(color) / 255d, Color.green(color) / 255d, Color.blue(color) / 255d};
        for (int i = 0; i < 3; i++) rgb[i] = rgb[i] <= .04045 ? rgb[i] / 12.92 : Math.pow((rgb[i] + .055) / 1.055, 2.4);
        return .2126 * rgb[0] + .7152 * rgb[1] + .0722 * rgb[2];
    }
}
