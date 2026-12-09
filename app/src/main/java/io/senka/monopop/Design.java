package io.senka.monopop;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

/** Compatibility facade for the existing renderers; semantic tokens remain immutable. */
final class Design {
    static final String[] PALETTES={"#BFC8D8","#ACC8E8","#B3CEB5","#E9B99E","#DDB5C4","#E0CFAC","#A8D4CD","#B4BECF"};
    final int surface,raised,container,variant,text,secondary,textMuted,accent,onAccent,track,outline;
    final boolean light;
    final String backdrop,surfaceMode;
    final int outerOpacity,innerOpacity,interactiveOpacity;
    final DesignTokens tokens;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("monopop",Context.MODE_PRIVATE);}
    Design(Context c){this(c,-1,"");}
    Design(Context c,int id){this(c,id,"clock");}
    Design(Context c,int id,String type){
        WidgetAppearance a=WidgetAppearance.resolve(c,type,id);
        HarmonyEngine.Source source=HarmonyEngine.source(c);
        boolean systemLight=(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_NO;
        light="light".equalsIgnoreCase(a.themeMode)||("wallpaper".equalsIgnoreCase(a.themeMode)&&source.lightHint)
            ||("system".equalsIgnoreCase(a.themeMode)&&systemLight);
        tokens=HarmonyEngine.palette(c,a,light);
        surfaceMode=a.surfaceMode;
        backdrop=surfaceMode.equals("bare")?"transparent":surfaceMode.equals("floating")?"partial":"full";
        outerOpacity=surfaceMode.equals("solid")?100:surfaceMode.equals("floating")||surfaceMode.equals("bare")?0:a.outerOpacity;
        innerOpacity=surfaceMode.equals("solid")?100:surfaceMode.equals("bare")?0:a.innerOpacity;
        interactiveOpacity=surfaceMode.equals("solid")?100:a.interactiveOpacity;
        surface=withOpacity(tokens.surface,outerOpacity);
        raised=withOpacity(tokens.raised,innerOpacity);
        container=withOpacity(tokens.container,innerOpacity);
        variant=withOpacity(tokens.variant,innerOpacity);
        text=tokens.text;secondary=tokens.textSecondary;textMuted=tokens.textMuted;
        accent=tokens.accent;onAccent=tokens.onAccent;
        track=withOpacity(tokens.track,innerOpacity);outline=tokens.outline;
    }
    static int withOpacity(int color,int percent){return Color.argb(Math.round(Color.alpha(color)*Math.max(0,Math.min(100,percent))/100f),
        Color.red(color),Color.green(color),Color.blue(color));}
    static int mix(int a,int b,float f){f=Math.max(0,Math.min(1,f));return Color.argb(Math.round(Color.alpha(a)*(1-f)+Color.alpha(b)*f),
        Math.round(Color.red(a)*(1-f)+Color.red(b)*f),Math.round(Color.green(a)*(1-f)+Color.green(b)*f),
        Math.round(Color.blue(a)*(1-f)+Color.blue(b)*f));}
    static int dp(Context c,float d){return Math.round(c.getResources().getDisplayMetrics().density*d);}
    static GradientDrawable bg(Context c,int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(c,r));return g;}
}
