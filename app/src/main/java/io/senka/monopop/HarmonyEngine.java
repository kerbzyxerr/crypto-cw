package io.senka.monopop;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.LruCache;
import me.tatarka.google.material.hct.Hct;

/** Observes wallpaper sources, persists their fingerprint and reuses semantic snapshots. */
final class HarmonyEngine {
    static final class Source {
        final int primary,secondary,tertiary;
        final boolean lightHint,available;
        final String fingerprint;
        Source(int p,int s,int t,boolean light,boolean available){
            primary=p;secondary=s;tertiary=t;lightHint=light;this.available=available;
            fingerprint=Integer.toHexString(p)+":"+Integer.toHexString(s)+":"+Integer.toHexString(t)+":"+light;
        }
    }
    private static final LruCache<String,DesignTokens> CACHE=new LruCache<>(32);
    private static Source last;
    private static long lastRead;
    static synchronized Source source(Context c){return source(c,false);}
    private static synchronized Source source(Context c,boolean force){
        if(DesignLab.scenario(c)!=null)return new Source(0xffbd574e,0xffb77367,0xff89838a,false,true);
        long now=android.os.SystemClock.elapsedRealtime();
        if(!force&&last!=null&&now-lastRead<2000)return last;
        lastRead=now;
        SharedPreferences p=Design.prefs(c);
        WallpaperColors colors=null;
        try {WallpaperManager manager=c.getSystemService(WallpaperManager.class);
            if(manager!=null)colors=manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
        }catch(RuntimeException ignored){}
        if(colors!=null&&colors.getPrimaryColor()!=null){
            int primary=colors.getPrimaryColor().toArgb();
            int secondary=colors.getSecondaryColor()==null?primary:colors.getSecondaryColor().toArgb();
            int tertiary=colors.getTertiaryColor()==null?secondary:colors.getTertiaryColor().toArgb();
            boolean light=Build.VERSION.SDK_INT>=31?(colors.getColorHints()&WallpaperColors.HINT_SUPPORTS_DARK_TEXT)!=0
                :Hct.fromInt(primary).getTone()>=60;
            Source s=new Source(primary,secondary,tertiary,light,true);
            if(last==null||!last.fingerprint.equals(s.fingerprint))last=s;
            if(!s.fingerprint.equals(p.getString("harmony.fingerprint",""))){
                p.edit().putString("harmony.fingerprint",s.fingerprint).putInt("harmony.primary",primary)
                    .putInt("harmony.secondary",secondary).putInt("harmony.tertiary",tertiary)
                    .putBoolean("harmony.light",light).apply();
                CACHE.evictAll();
            }
            return s;
        }
        if(last!=null)return last;
        int primary=p.getInt("harmony.primary",systemFallback(c,p));
        return new Source(primary,p.getInt("harmony.secondary",primary),p.getInt("harmony.tertiary",primary),
            p.getBoolean("harmony.light",false),false);
    }
    static void refreshIfChanged(Context c){
        String old=Design.prefs(c).getString("harmony.appliedFingerprint","");
        Source current=source(c,true);
        if(!current.fingerprint.equals(old)){
            Design.prefs(c).edit().putString("harmony.appliedFingerprint",current.fingerprint).apply();
            Widgets.refreshHarmony(c);
        }
    }
    static synchronized DesignTokens palette(Context c,WidgetAppearance a,boolean light){
        Source s=source(c);
        int seed="Harmony".equals(a.paletteMode)?s.primary:a.customSeedColor;
        int companion="Harmony".equals(a.paletteMode)?s.secondary:seed;
        String key=s.fingerprint+":"+a.paletteMode+":"+a.harmonyStrength+":"+light+":"+seed+":"+a.surfaceMode;
        DesignTokens result=CACHE.get(key);
        if(result==null){result=DesignTokens.create(seed,companion,light,a.paletteMode,a.harmonyStrength,"full");CACHE.put(key,result);}
        return result;
    }
    private static int systemFallback(Context c,SharedPreferences p){
        if(Build.VERSION.SDK_INT>=31)try{return c.getColor(android.R.color.system_accent1_500);}catch(RuntimeException ignored){}
        return p.getInt("accent",0xffbfc8d8);
    }
}
