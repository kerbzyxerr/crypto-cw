package io.senka.monopop;
import android.content.Context;
import android.graphics.*;
import android.widget.RemoteViews;
final class MusicTile {
 static RemoteViews build(Context c,int id,int w,int h){
  Design d=new Design(c,id,"music");Bitmap cover=TrackStore.cover(c);int accent=d.accent;
  if(cover!=null&&WidgetAppearance.flag(c,"music",id,"music_artwork_palette",false)){
   Bitmap sample=Bitmap.createScaledBitmap(cover,1,1,true);int raw=sample.getPixel(0,0);
   accent=DesignTokens.create(raw,d.light,"Custom",65,"full").accent;
  }
  int bg=Design.withOpacity(Design.mix(d.tokens.surface,accent,.12f),d.outerOpacity);RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.music_tile);
  v.setInt(R.id.surface,"setColorFilter",bg);v.setImageViewBitmap(R.id.art,Widgets.art(c,cover,d,384));
  Widgets.text(v,R.id.value,TrackStore.title(c).isEmpty()?"Нет музыки":TrackStore.title(c),d.text);Widgets.text(v,R.id.sub,TrackStore.artist(c),d.secondary);
  boolean playing=MediaWatcher.playing(MediaWatcher.choose(c,MediaWatcher.sessions(c)));
  int[] ids={R.id.left,R.id.middle,R.id.right};int[] icons={R.drawable.ic_prev,playing?R.drawable.ic_pause:R.drawable.ic_play,R.drawable.ic_next};String[] actions={"prev","play","next"};
  for(int i=0;i<3;i++){v.setImageViewResource(ids[i],icons[i]);v.setInt(ids[i],"setColorFilter",i==1?0xff202124:d.text);v.setInt(ids[i],"setBackgroundColor",android.graphics.Color.TRANSPARENT);Widgets.click(v,ids[i],c,id,"music",actions[i]);v.setContentDescription(ids[i],Widgets.description("music",actions[i]));}
  v.setImageViewBitmap(R.id.music_controls_bg,controls(Design.withOpacity(accent,d.interactiveOpacity),
   Design.withOpacity(Design.mix(d.tokens.surface,d.text,.10f),d.interactiveOpacity)));Widgets.click(v,R.id.root,c,id,"music","open");Widgets.click(v,R.id.art,c,id,"music","open");return v;
 }
 static Bitmap controls(int accent,int secondary){Bitmap b=Bitmap.createBitmap(420,112,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(3);p.setColor(secondary);c.drawRoundRect(0,0,420,112,56,56,p);p.setColor(accent);c.drawRoundRect(108,5,312,107,51,51,p);return b;}
}
