package io.senka.monopop;

import static org.junit.Assert.*;
import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class WidgetRenderTest {
    @Test public void everyWidgetRendersAtAllLabSizes() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        for (String key : Widgets.KEYS) {
            for (int[] size : DesignLab.SIZES) {
                View view = Widgets.build(context, -1, key, size[0], size[1])
                    .apply(context, new FrameLayout(context));
                assertNotNull(key + " " + size[0] + "x" + size[1], view);
            }
        }
    }
}
