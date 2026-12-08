package io.senka.monopop;
import android.content.*; import android.content.res.Configuration; import android.graphics.Color; import android.graphics.drawable.GradientDrawable;
final class Design {
 static final String[] PALETTES={"#BFC8D8","#ACC8E8","#B3CEB5","#E9B99E","#DDB5C4","#E0CFAC","#A8D4CD","#B4BECF"};
 final int surface, text, secondary, accent, track, onAccent; final boolean light;
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("monopop",0);}
 Design(Context c){ String theme=prefs(c).getString("theme","dark"); light=theme.equals("light")||(theme.equals("system")&&(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_NO); String mode=prefs(c).getString("mode","Graphite"); int a=prefs(c).getInt("accent",Color.parseColor(PALETTES[0])); int base=light?0xfff0f0f3:0xff222326; if(mode.equals("Pop")){surface=a;text=0xff222326;secondary=0xff41414b;accent=0xff29293a;onAccent=0xfff1f1f3;}else{surface=mode.equals("Tonal")?mix(base,a,light?.23f:.13f):base;text=light?0xff222326:0xfff1f1f3;secondary=light?0xff555660:0xffb5b6bc;accent=light?mix(a,0xff222326,.65f):a;onAccent=light?0xfffafafa:0xff222326;} track=mix(surface,text,.15f); }
 static int mix(int a,int b,float f){return Color.rgb(Math.round(Color.red(a)*(1-f)+Color.red(b)*f),Math.round(Color.green(a)*(1-f)+Color.green(b)*f),Math.round(Color.blue(a)*(1-f)+Color.blue(b)*f));}
 static int dp(Context c,float d){return Math.round(c.getResources().getDisplayMetrics().density*d);}
 static GradientDrawable bg(Context c,int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(c,r));return g;}
}
