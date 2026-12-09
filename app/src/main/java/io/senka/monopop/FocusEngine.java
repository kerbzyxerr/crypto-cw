package io.senka.monopop;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.SystemClock;

/** Monotonic focus sessions, persisted per widget and marked interrupted after reboot. */
final class FocusEngine {
    static final String ACTION="io.senka.monopop.FOCUS_TIMER";
    static final long DEFAULT_DURATION=25*60*1000L;
    static final class State {
        final String mode,status,sessionId;
        final long duration,remaining,elapsed;
        final int cycle;
        State(String mode,String status,String id,long duration,long remaining,long elapsed,int cycle){
            this.mode=mode;this.status=status;sessionId=id;this.duration=duration;this.remaining=remaining;
            this.elapsed=elapsed;this.cycle=cycle;
        }
        boolean running(){return "running".equals(status);}
    }
    private static String key(int id,String field){return id<0?"focus."+field:WidgetAppearance.key(id,"focus."+field);}
    static synchronized State state(Context c,int id){
        SharedPreferences p=Data.p(c);
        if(!p.contains(key(id,"status"))&&p.contains("focus_end"))migrate(p,id);
        String mode=p.getString(key(id,"mode"),"countdown"),status=p.getString(key(id,"status"),"idle");
        long duration=Math.max(1000,p.getLong(key(id,"duration"),DEFAULT_DURATION));
        long remaining=Math.max(0,p.getLong(key(id,"remaining"),duration));
        long elapsed=Math.max(0,p.getLong(key(id,"elapsed"),0));
        long now=SystemClock.elapsedRealtime();
        if("running".equals(status)){
            long bootBase=p.getLong(key(id,"bootBase"),Long.MIN_VALUE);
            if(bootBase<0||Math.abs((System.currentTimeMillis()-now)-bootBase)>120000){
                status="interrupted";p.edit().putString(key(id,"status"),status).apply();
            }else{
                long delta=Math.max(0,now-p.getLong(key(id,"startElapsed"),now));
                if("stopwatch".equals(mode))elapsed=Math.min(Long.MAX_VALUE-delta,elapsed)+delta;
                else remaining=Math.max(0,remaining-delta);
                if(remaining==0&&!"stopwatch".equals(mode)){
                    status="completed";p.edit().putString(key(id,"status"),status).putLong(key(id,"remaining"),0).apply();
                }
            }
        }
        return new State(mode,status,p.getString(key(id,"sessionId"),""),duration,remaining,elapsed,
            p.getInt(key(id,"cycle"),0));
    }
    private static void migrate(SharedPreferences p,int id){
        long oldEnd=p.getLong("focus_end",0),left=p.getLong("focus_left",DEFAULT_DURATION);
        long remaining=oldEnd>0?Math.max(0,oldEnd-System.currentTimeMillis()):left;
        p.edit().putString(key(id,"status"),oldEnd>System.currentTimeMillis()?"paused":"idle")
            .putLong(key(id,"duration"),DEFAULT_DURATION).putLong(key(id,"remaining"),remaining).apply();
    }
    static synchronized State action(Context c,int id,String action){
        SharedPreferences p=Data.p(c);State before=state(c,id);SharedPreferences.Editor edit=p.edit();
        long now=SystemClock.elapsedRealtime();
        switch(action){
            case "reset":case "stop":edit.putString(key(id,"status"),"idle").putLong(key(id,"remaining"),before.duration)
                .putLong(key(id,"elapsed"),0);break;
            case "toggle":case "start":case "resume":
                if(before.running()){
                    edit.putString(key(id,"status"),"paused").putLong(key(id,"remaining"),before.remaining)
                        .putLong(key(id,"elapsed"),before.elapsed);
                }else if(!"completed".equals(before.status)||!"toggle".equals(action)){
                    edit.putString(key(id,"status"),"running").putLong(key(id,"startElapsed"),now)
                        .putLong(key(id,"bootBase"),System.currentTimeMillis()-now)
                        .putLong(key(id,"remaining"),before.remaining>0?before.remaining:before.duration)
                        .putString(key(id,"sessionId"),before.sessionId.isEmpty()?java.util.UUID.randomUUID().toString():before.sessionId);
                }break;
            case "skipBreak":case "next":edit.putString(key(id,"status"),"idle").putInt(key(id,"cycle"),before.cycle+1)
                .putLong(key(id,"remaining"),before.duration);break;
            default:throw new IllegalArgumentException(action);
        }
        edit.commit();State after=state(c,id);schedule(c,id,after);return after;
    }
    static void setMode(Context c,int id,String mode,long duration){
        if(!mode.equals("countdown")&&!mode.equals("stopwatch")&&!mode.equals("pomodoro")&&!mode.equals("custom"))throw new IllegalArgumentException(mode);
        long safe=Math.max(1000,Math.min(24*60*60*1000L,duration));
        Data.p(c).edit().putString(key(id,"mode"),mode).putString(key(id,"status"),"idle")
            .putLong(key(id,"duration"),safe).putLong(key(id,"remaining"),safe).putLong(key(id,"elapsed"),0).apply();
        schedule(c,id,state(c,id));
    }
    private static void schedule(Context c,int id,State s){
        AlarmManager alarms=c.getSystemService(AlarmManager.class);
        Intent intent=new Intent(c,RefreshReceiver.class).setAction(ACTION).putExtra("widget_id",id);
        PendingIntent pending=PendingIntent.getBroadcast(c,id,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        alarms.cancel(pending);
        if(s.running()&&!"stopwatch".equals(s.mode))alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis()+s.remaining,pending);
    }
    static void cancel(Context c,int id){
        Intent intent=new Intent(c,RefreshReceiver.class).setAction(ACTION).putExtra("widget_id",id);
        PendingIntent pending=PendingIntent.getBroadcast(c,id,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        c.getSystemService(AlarmManager.class).cancel(pending);
    }
    static void reschedule(Context c,int id){schedule(c,id,state(c,id));}
    static void onAlarm(Context c,int id){
        State s=state(c,id);
        if(!"completed".equals(s.status))return;
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        manager.createNotificationChannel(new NotificationChannel("focus","Фокус",NotificationManager.IMPORTANCE_DEFAULT));
        Intent open=new Intent(c,MainActivity.class).putExtra("configure","focus").putExtra("widget_id",id);
        PendingIntent content=PendingIntent.getActivity(c,id,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        manager.notify(id,new Notification.Builder(c,"focus").setSmallIcon(R.drawable.ic_app)
            .setContentTitle("Фокус завершён").setContentIntent(content).setAutoCancel(true).build());
    }
}
