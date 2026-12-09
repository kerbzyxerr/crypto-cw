package io.senka.monopop;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class CoreEngineTest {
    @Test public void inheritanceAndInstanceIsolation() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p=Design.prefs(c);
        p.edit().putString("mode","Graphite").putString(WidgetAppearance.family("clock","mode"),"Harmony")
            .putString(WidgetAppearance.key(7001,"mode"),"Custom")
            .putString(WidgetAppearance.key(7001,"surfaceMode"),"bare")
            .putString(WidgetAppearance.key(7001,"paletteInheritance"),"global")
            .putInt(WidgetAppearance.key(7001,"outerOpacity"),17).commit();
        try {
            WidgetAppearance first=WidgetAppearance.resolve(c,"clock",7001);
            WidgetAppearance second=WidgetAppearance.resolve(c,"clock",7002);
            assertEquals("Graphite",first.paletteMode);
            assertEquals("Harmony",second.paletteMode);
            assertEquals("bare",first.surfaceMode);
            assertEquals("solid",second.surfaceMode);
            assertEquals(17,first.outerOpacity);
            assertEquals(100,second.outerOpacity);
        } finally {
            WidgetAppearance.delete(c,7001);WidgetAppearance.delete(c,7002);
            p.edit().remove(WidgetAppearance.family("clock","mode")).remove("mode").commit();
        }
    }

    @Test public void hctHandlesAchromaticAndStrength() {
        for(int seed:new int[]{Color.RED,Color.GREEN,Color.BLUE,0xffff8800,0xff8000bb,
            0xffdddddd,0xff222222,Color.BLACK,Color.WHITE})for(boolean light:new boolean[]{false,true}){
            DesignTokens graphite=DesignTokens.graphite(light);
            DesignTokens zero=DesignTokens.create(seed,light,"Harmony",0,"full");
            assertEquals(graphite.surface,zero.surface);
            DesignTokens full=DesignTokens.create(seed,light,"Harmony",100,"full");
            assertTrue(DesignTokens.contrast(full.text,full.surface)>=4.5);
            assertTrue(DesignTokens.contrast(full.onAccent,full.accent)>=4.5);
            if(me.tatarka.google.material.hct.Hct.fromInt(seed).getChroma()<8)
                assertTrue(me.tatarka.google.material.hct.Hct.fromInt(full.accent).getChroma()<8);
            int halfway=DesignTokens.create(seed,light,"Harmony",50,"full").accent;
            assertNotEquals(Color.TRANSPARENT,halfway);
        }
    }

    @Test public void planReportsInvalidGeometryButAllowsDeclaredOverlay() {
        List<RenderPlan.Element> items=new ArrayList<>();
        items.add(new RenderPlan.Element("a","text",0,0,50,12,1,"TextPrimary","Text",1,"none",null,
            1,null, "a",12,10,500,1,0,0));
        items.add(new RenderPlan.Element("b","text",10,0,50,12,2,"TextPrimary","Text",1,"none",null,
            1,null, "b",12,10,500,1,0,0));
        RenderPlan plan=new RenderPlan(60,40,"clock","clock.bold","compact",items);
        assertTrue(LayoutValidator.validate(plan,null).toString().contains("overlap"));
        items.clear();items.add(new RenderPlan.Element("bad","interaction",-2,0,20,20,0,"Transparent","InteractiveSurface",
            1,"none","open",1,"", "open",0,0,0,0,48,0));
        assertFalse(LayoutValidator.validate(new RenderPlan(60,40,"clock","clock.bold","compact",items),null).isEmpty());
    }

    @Test public void actualWidgetCornersAreTransparentInBareMode() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p=Design.prefs(c);
        p.edit().putString("surfaceMode","bare").commit();
        try {
            for(String type:new String[]{"clock","music","calendar","screen","focus"}){
                FrameLayout host=new FrameLayout(c);
                View widget=Widgets.build(c,-1,type,140,140).apply(c,host);
                host.addView(widget);
                int px=Design.dp(c,140);
                host.measure(View.MeasureSpec.makeMeasureSpec(px,View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(px,View.MeasureSpec.EXACTLY));
                host.layout(0,0,px,px);
                Bitmap bitmap=Bitmap.createBitmap(px,px,Bitmap.Config.ARGB_8888);
                host.draw(new Canvas(bitmap));
                assertEquals(type,0,Color.alpha(bitmap.getPixel(0,0)));
                bitmap.recycle();
            }
        } finally {p.edit().remove("surfaceMode").commit();}
    }

    @Test public void independentOpacityIsAppliedToOuterSurface() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences p=Design.prefs(c);
        try {
            for(int opacity:new int[]{0,25,50,75,100}){
                p.edit().putString("surfaceMode","translucent").putInt("outerOpacity",opacity).commit();
                Design d=new Design(c,-1,"clock");
                Bitmap b=ClockFace.bitmap(c,d,0,140,140,false,false,"");
                int alpha=Color.alpha(b.getPixel(b.getWidth()/2,Math.max(1,b.getHeight()/20)));
                assertEquals(opacity,alpha*100/255,2);
                b.recycle();
            }
        }finally{p.edit().remove("surfaceMode").remove("outerOpacity").commit();}
    }
    @Test public void focusSessionsSurvivePauseAndRejectStaleBootClock() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        int first=7101,second=7102;
        try {
            FocusEngine.action(c,first,"start");
            assertTrue(FocusEngine.state(c,first).running());
            assertFalse(FocusEngine.state(c,second).running());
            FocusEngine.action(c,first,"toggle");
            assertEquals("paused",FocusEngine.state(c,first).status);
            FocusEngine.action(c,first,"resume");
            assertEquals("running",FocusEngine.state(c,first).status);
            Design.prefs(c).edit().putLong(WidgetAppearance.key(first,"focus.bootBase"),1).commit();
            assertEquals("interrupted",FocusEngine.state(c,first).status);
        }finally{
            FocusEngine.cancel(c,first);WidgetAppearance.delete(c,first);WidgetAppearance.delete(c,second);
        }
    }
}
