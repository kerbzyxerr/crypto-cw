package io.senka.monopop;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;

/** Resolved, versioned appearance for one AppWidget instance. */
final class WidgetAppearance {
    static final int SCHEMA = 1;
    final int id, schemaVersion, customSeedColor, harmonyStrength, outerOpacity, innerOpacity,
        interactiveOpacity, fontWeight, cornerRadiusOverride;
    final String widgetType, designId, paletteMode, paletteInheritance, themeMode, surfaceMode,
        surfaceInheritance,typographyInheritance,typographyId, enabledModules, modulePreferences, familySpecificSettings;

    private WidgetAppearance(Builder b) {
        id=b.id; schemaVersion=SCHEMA; widgetType=b.type; designId=b.designId;
        paletteMode=b.paletteMode; paletteInheritance=b.paletteInheritance; customSeedColor=b.seed;
        harmonyStrength=b.strength; themeMode=b.themeMode; surfaceMode=b.surfaceMode;
        outerOpacity=b.outer; innerOpacity=b.inner; interactiveOpacity=b.interactive;
        surfaceInheritance=b.surfaceInheritance;typographyInheritance=b.typographyInheritance;
        typographyId=b.typographyId; fontWeight=b.fontWeight; enabledModules=b.modules;
        modulePreferences=b.modulePreferences; cornerRadiusOverride=b.radius;
        familySpecificSettings=b.familySettings;
    }

    static WidgetAppearance resolve(Context context, String type, int id) {
        SharedPreferences p=Design.prefs(context);
        migrate(p,type,id);
        Builder b=new Builder(type,id);
        b.designId=string(p,type,id,"designId",type.equals("clock")?"clock.bold":type+".default");
        b.paletteInheritance=string(p,type,id,"paletteInheritance","inherit");
        b.paletteMode=groupString(p,type,id,"mode","Graphite",b.paletteInheritance);
        b.seed=groupInt(p,type,id,"accent",0xffbfc8d8,b.paletteInheritance);
        b.strength=clamp(groupInt(p,type,id,"harmony_intensity",60,b.paletteInheritance));
        b.themeMode=groupString(p,type,id,"theme","system",b.paletteInheritance);
        b.surfaceInheritance=string(p,type,id,"surfaceInheritance","inherit");
        b.surfaceMode=normalizeSurface(groupString(p,type,id,"surfaceMode",groupString(p,type,id,"backdrop","solid",b.surfaceInheritance),b.surfaceInheritance));
        b.outer=clamp(groupInt(p,type,id,"outerOpacity",100,b.surfaceInheritance));
        b.inner=clamp(groupInt(p,type,id,"innerOpacity",100,b.surfaceInheritance));
        b.interactive=clamp(groupInt(p,type,id,"interactiveOpacity",100,b.surfaceInheritance));
        b.typographyInheritance=string(p,type,id,"typographyInheritance","inherit");
        b.typographyId=groupString(p,type,id,"typographyId","system.sans",b.typographyInheritance);
        b.fontWeight=Math.max(100,Math.min(900,groupInt(p,type,id,"fontWeight",500,b.typographyInheritance)));
        b.modules=string(p,type,id,"enabledModules","");
        b.modulePreferences=string(p,type,id,"modulePreferences","{}");
        b.radius=integer(p,type,id,"cornerRadiusOverride",-1);
        b.familySettings=string(p,type,id,"familySpecificSettings","{}");
        return new WidgetAppearance(b);
    }

    static String key(int id,String field){return "widget."+id+"."+field;}
    static String family(String type,String field){return "family."+type+"."+field;}
    static String setting(Context c,String type,int id,String field,String fallback){return string(Design.prefs(c),type,id,field,fallback);}
    static boolean flag(Context c,String type,int id,String field,boolean fallback){
        SharedPreferences p=Design.prefs(c);
        try {if(id>=0&&p.contains(key(id,field)))return p.getBoolean(key(id,field),fallback);
            if(id>=0&&p.contains(field+"_"+id))return p.getBoolean(field+"_"+id,fallback);
            if(p.contains(family(type,field)))return p.getBoolean(family(type,field),fallback);
            return p.getBoolean(field,fallback);
        }catch(ClassCastException e){return fallback;}
    }
    static void setString(Context c,int id,String field,String value){Design.prefs(c).edit().putString(key(id,field),value).putInt(key(id,"schemaVersion"),SCHEMA).apply();}
    static void setInt(Context c,int id,String field,int value){Design.prefs(c).edit().putInt(key(id,field),value).putInt(key(id,"schemaVersion"),SCHEMA).apply();}

    private static String string(SharedPreferences p,String type,int id,String field,String fallback){
        String legacy=id>=0?field+"_"+id:"";
        try {
            if(id>=0&&p.contains(key(id,field)))return p.getString(key(id,field),fallback);
            if(id>=0&&p.contains(legacy))return p.getString(legacy,fallback);
            if(p.contains(family(type,field)))return p.getString(family(type,field),fallback);
            return p.getString(field,fallback);
        }catch(ClassCastException e){return fallback;}
    }
    private static String groupString(SharedPreferences p,String type,int id,String field,String fallback,String inheritance){
        if("global".equals(inheritance))try{return p.getString(field,fallback);}catch(ClassCastException e){return fallback;}
        if("family".equals(inheritance))try{return p.getString(family(type,field),p.getString(field,fallback));}catch(ClassCastException e){return fallback;}
        return string(p,type,id,field,fallback);
    }
    private static int groupInt(SharedPreferences p,String type,int id,String field,int fallback,String inheritance){
        if("global".equals(inheritance))try{return p.getInt(field,fallback);}catch(ClassCastException e){return fallback;}
        if("family".equals(inheritance))try{return p.getInt(family(type,field),p.getInt(field,fallback));}catch(ClassCastException e){return fallback;}
        return integer(p,type,id,field,fallback);
    }
    private static int integer(SharedPreferences p,String type,int id,String field,int fallback){
        String legacy=id>=0?field+"_"+id:"";
        try {
            if(id>=0&&p.contains(key(id,field)))return p.getInt(key(id,field),fallback);
            if(id>=0&&p.contains(legacy))return p.getInt(legacy,fallback);
            if(p.contains(family(type,field)))return p.getInt(family(type,field),fallback);
            return p.getInt(field,fallback);
        }catch(ClassCastException e){return fallback;}
    }
    private static int clamp(int n){return Math.max(0,Math.min(100,n));}
    private static String normalizeSurface(String s){
        switch(s==null?"":s.toLowerCase(java.util.Locale.ROOT)){case "full":case "solid":return "solid";case "partial":case "floating":return "floating";
            case "transparent":case "bare":return "bare";case "translucent":return "translucent";default:return "solid";}
    }
    private static void migrate(SharedPreferences p,String type,int id){
        if(id<0||p.contains(key(id,"schemaVersion")))return;
        SharedPreferences.Editor e=p.edit();boolean changed=false;
        for(String field:new String[]{"mode","theme","backdrop","accent","harmony_intensity","clock_date","clock_progress","clock_zone"}){
            String old=field+"_"+id;
            if(p.contains(old)){Object v=p.getAll().get(old);if(v instanceof String)e.putString(key(id,field),(String)v);
                else if(v instanceof Integer)e.putInt(key(id,field),(Integer)v);
                else if(v instanceof Boolean)e.putBoolean(key(id,field),(Boolean)v);changed=true;}
        }
        if(type.equals("clock")&&p.contains("clock_style_"+id)){
            int index=p.getInt("clock_style_"+id,0);
            e.putString(key(id,"designId"),ClockFace.stableId(index));changed=true;
        }
        if(changed)e.putInt(key(id,"schemaVersion"),SCHEMA).apply();
    }
    static void delete(Context c,int id){
        SharedPreferences p=Design.prefs(c);SharedPreferences.Editor e=p.edit();
        for(String key:p.getAll().keySet())if(key.startsWith("widget."+id+"."))e.remove(key);
        for(String field:new String[]{"clock_style","clock_date","clock_progress","clock_zone","mode","theme","backdrop","accent","harmony_intensity"})e.remove(field+"_"+id);
        e.apply();
    }
    static void restore(Context c,String type,int[] oldIds,int[] newIds){
        SharedPreferences p=Design.prefs(c);for(int id:oldIds)migrate(p,type,id);
        SharedPreferences.Editor e=p.edit();Map<String,?> all=p.getAll();
        for(int i=0;i<Math.min(oldIds.length,newIds.length);i++){
            String prefix="widget."+oldIds[i]+".";
            for(Map.Entry<String,?> entry:all.entrySet())if(entry.getKey().startsWith(prefix)){
                String target="widget."+newIds[i]+"."+entry.getKey().substring(prefix.length());
                Object v=entry.getValue();if(v instanceof String)e.putString(target,(String)v);
                else if(v instanceof Integer)e.putInt(target,(Integer)v);
                else if(v instanceof Boolean)e.putBoolean(target,(Boolean)v);
                e.remove(entry.getKey());
            }
        }
        e.apply();
    }
    private static final class Builder {
        final String type;final int id;String designId,paletteMode,paletteInheritance,themeMode,surfaceMode,surfaceInheritance,typographyInheritance,typographyId,modules,modulePreferences,familySettings;
        int seed,strength,outer,inner,interactive,fontWeight,radius;
        Builder(String type,int id){this.type=type;this.id=id;}
    }
}
