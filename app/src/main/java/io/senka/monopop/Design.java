package io.senka.monopop;
import android.app.WallpaperColors; import android.app.WallpaperManager; import android.content.*; import android.content.res.Configuration; import android.graphics.Color; import android.graphics.drawable.GradientDrawable; import android.os.Build; import me.tatarka.google.material.hct.Hct;
final class Design {
 static final String[] PALETTES={"#BFC8D8","#ACC8E8","#B3CEB5","#E9B99E","#DDB5C4","#E0CFAC","#A8D4CD","#B4BECF"};
 final int surface, raised, text, secondary, accent, track, onAccent; final boolean light; final String backdrop;
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("monopop",0);}
 Design(Context c){this(c,-1);}
 Design(Context c,int id){
  android.content.SharedPreferences p=prefs(c);
  String theme=p.getString(id<0?"theme":"theme_"+id,p.getString("theme","system"));
  String mode=p.getString(id<0?"mode":"mode_"+id,p.getString("mode","Graphite"));
  String backdrop=p.getString(id<0?"backdrop":"backdrop_"+id,p.getString("backdrop","full"));
  this.backdrop=backdrop;
  int strength=p.getInt(id<0?"harmony_intensity":"harmony_intensity_"+id,p.getInt("harmony_intensity",60));
  int seed=p.getInt(id<0?"accent":"accent_"+id,p.getInt("accent",Color.parseColor(PALETTES[0])));
  WallpaperColors colors=null;
  if("Harmony".equals(mode)||"system".equals(theme))try{colors=c.getSystemService(WallpaperManager.class).getWallpaperColors(WallpaperManager.FLAG_SYSTEM);}catch(Exception ignored){}
  if("Harmony".equals(mode)&&colors!=null&&colors.getPrimaryColor()!=null)seed=colors.getPrimaryColor().toArgb();
  boolean wallpaperLight=colors!=null&&colors.getPrimaryColor()!=null&&(Build.VERSION.SDK_INT>=31
   ?(colors.getColorHints()&WallpaperColors.HINT_SUPPORTS_DARK_TEXT)!=0
   :Hct.fromInt(colors.getPrimaryColor().toArgb()).getTone()>=60);
  boolean systemLight=(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_NO;
  light="light".equals(theme)||("system".equals(theme)&&(colors!=null?wallpaperLight:systemLight));
  DesignTokens t=DesignTokens.create(seed,light,mode,strength,backdrop);
  surface=t.surface;raised=t.raised;text=t.text;secondary=t.secondary;accent=t.accent;onAccent=t.onAccent;track=t.track;
 }
 static int mix(int a,int b,float f){return Color.rgb(Math.round(Color.red(a)*(1-f)+Color.red(b)*f),Math.round(Color.green(a)*(1-f)+Color.green(b)*f),Math.round(Color.blue(a)*(1-f)+Color.blue(b)*f));}
 static int dp(Context c,float d){return Math.round(c.getResources().getDisplayMetrics().density*d);}
 static GradientDrawable bg(Context c,int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(c,r));return g;}
}
