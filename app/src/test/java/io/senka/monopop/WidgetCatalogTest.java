package io.senka.monopop;

import static org.junit.Assert.*;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public class WidgetCatalogTest {
    @Test public void catalogHasOneProviderPerUniqueWidget() {
        assertEquals(16, Widgets.KEYS.length);
        assertEquals(Widgets.KEYS.length, Widgets.LABELS.length);
        assertEquals(Widgets.KEYS.length, Widgets.CLASSES.length);
        Set<String> keys = new HashSet<>();
        for (String key : Widgets.KEYS) {
            assertTrue("Duplicate widget key: " + key, keys.add(key));
            assertTrue(Widgets.index(key) >= 0);
        }
    }
}
