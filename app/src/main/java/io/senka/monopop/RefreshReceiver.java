package io.senka.monopop;
import android.content.*;
public final class RefreshReceiver extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){
  if(Intent.ACTION_WALLPAPER_CHANGED.equals(i.getAction())){
   PendingResult result=goAsync();
   new Thread(()->{try{Widgets.refreshAll(c.getApplicationContext());}finally{result.finish();}},"wallpaper-refresh").start();
  }else Widgets.refreshAll(c);
 }
}
