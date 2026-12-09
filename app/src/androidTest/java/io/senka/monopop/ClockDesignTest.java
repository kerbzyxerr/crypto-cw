package io.senka.monopop;

import static org.junit.Assert.*;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextClock;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import me.tatarka.google.material.hct.Hct;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class ClockDesignTest {
    @Test public void harmonyKeepsReadableMutedColors() {
        for (int seed : new int[]{0xffff0000, 0xff00ff00, 0xff0000ff, 0xff808080})
            for (boolean light : new boolean[]{true, false})
                for (String mode : new String[]{"Graphite", "Harmony", "Tonal", "Custom"}) {
                    DesignTokens t = DesignTokens.create(seed, light, mode, 100, "full");
                    assertTrue(mode, DesignTokens.contrast(t.text, t.surface) >= 7);
                    assertTrue(mode, DesignTokens.contrast(t.onAccent, t.accent) >= 4.5);
                    assertTrue(mode, Hct.fromInt(t.accent).getChroma() <= 34);
                }
    }

    @Test public void geometryHandlesNineAndIntermediateSizes() {
        assertEquals(ClockFace.COMPACT, ClockFace.composition(140, 70));
        assertEquals(ClockFace.TALL, ClockFace.composition(140, 210));
        assertEquals(ClockFace.WIDE, ClockFace.composition(280, 140));
        for (int[] size : new int[][]{{141, 74}, {176, 118}, {235, 154}, {271, 202}}) {
            assertTrue(ClockFace.composition(size[0], size[1]) >= 0);
        }
        assertEquals(Color.TRANSPARENT, DesignTokens.create(0xffff0000, false, "Harmony", 80, "transparent").surface);
    }

    @Test public void everyStyleInflatesAtEverySizeWithoutTextOverflow() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        for (int style = 0; style < ClockFace.STYLES.length; style++) {
            Context preview = new DesignLab.LabContext(context, "Graphite", "sample", style);
            for (int[] size : DesignLab.SIZES) {
                FrameLayout host = new FrameLayout(context);
                View widget = Widgets.build(preview, -1, "clock", size[0], size[1]).apply(context, host);
                host.addView(widget);
                int width = Design.dp(context, size[0]), height = Design.dp(context, size[1]);
                host.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
                host.layout(0, 0, width, height);
                assertEquals(ClockFace.STYLES[style], width, widget.getWidth());
                for (int id : new int[]{R.id.clock_live, R.id.clock_condensed, R.id.clock_editorial,
                    R.id.clock_hour, R.id.clock_minute, R.id.clock_split_hour, R.id.clock_split_minute}) {
                    if ((id == R.id.clock_split_hour || id == R.id.clock_split_minute)
                        && widget.findViewById(R.id.clock_split).getVisibility() != View.VISIBLE) continue;
                    TextClock clock = widget.findViewById(id);
                    if (clock == null || clock.getVisibility() != View.VISIBLE || clock.getText().length() == 0) continue;
                    float measured = clock.getPaint().measureText(clock.getText().toString());
                    assertTrue(ClockFace.STYLES[style] + " " + size[0] + "x" + size[1],
                        measured <= clock.getWidth() - clock.getPaddingLeft() - clock.getPaddingRight() + 2);
                }
            }
        }
    }
}
