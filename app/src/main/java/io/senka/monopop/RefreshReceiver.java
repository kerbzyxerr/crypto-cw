package io.senka.monopop;
import android.content.*;
public final class RefreshReceiver extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){
  if(FocusEngine.ACTION.equals(i.getAction())){
   int id=i.getIntExtra("widget_id",-1);FocusEngine.onAlarm(c,id);
   if(id>=0){android.appwidget.AppWidgetManager m=android.appwidget.AppWidgetManager.getInstance(c);
    if(m.getAppWidgetInfo(id)!=null)Widgets.render(c,m,id,"focus");}
   return;
  }
  if(Intent.ACTION_WALLPAPER_CHANGED.equals(i.getAction())){
   PendingResult result=goAsync();
   new Thread(()->{try{HarmonyEngine.refreshIfChanged(c.getApplicationContext());}finally{result.finish();}},"wallpaper-refresh").start();
  }else Widgets.refreshAll(c);
 }
}
