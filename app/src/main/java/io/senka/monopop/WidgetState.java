package io.senka.monopop;

import android.content.Context;

/** Small Android-data snapshot passed to layout and rendering for the five target families. */
final class WidgetState {
    final String type, title, subtitle;
    final int id;
    final long capturedAt, primaryValue;
    final boolean available, active;
    private WidgetState(String type,int id,long at,String title,String subtitle,long value,boolean available,boolean active){
        this.type=type;this.id=id;capturedAt=at;this.title=title;this.subtitle=subtitle;
        primaryValue=value;this.available=available;this.active=active;
    }
    static WidgetState capture(Context c,String type,int id){
        long now=System.currentTimeMillis();
        switch(type){
            case "clock":return new WidgetState(type,id,now,Data.day(),"",now,true,true);
            case "music":return new WidgetState(type,id,now,TrackStore.title(c),TrackStore.artist(c),0,
                !TrackStore.title(c).isEmpty(),MediaWatcher.playing(MediaWatcher.choose(c,MediaWatcher.sessions(c))));
            case "calendar":return new WidgetState(type,id,now,"Календарь","",0,
                c.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)==android.content.pm.PackageManager.PERMISSION_GRANTED,false);
            case "screen":return new WidgetState(type,id,now,"Экранное время","",-1,Data.usageAllowed(c),false);
            case "focus":return new WidgetState(type,id,now,"Фокус","",Data.focusLeft(c),true,Data.focusRunning(c));
            default:throw new IllegalArgumentException(type);
        }
    }
}
