package io.senka.monopop;

import android.content.*;
import android.media.session.*;
import android.media.MediaMetadata;
import android.os.*;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.*;

public final class MediaWatcher extends NotificationListenerService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<MediaSession.Token, Registration> registrations = new HashMap<>();
    private MediaSessionManager manager;
    private boolean connected;
    private MediaSession.Token lastSavedToken;
    private MediaMetadata lastSavedMetadata;
    private final MediaSessionManager.OnActiveSessionsChangedListener listener = sessions -> refresh();
    private final Runnable task = () -> refresh();
    static List<MediaController> sessions(Context c) {
        if(DesignLab.scenario(c)!=null)return Collections.emptyList();
        try { return c.getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(c, MediaWatcher.class)); }
        catch (RuntimeException e) { return Collections.emptyList(); }
    }
    static boolean playing(MediaController mc) {
        if (mc == null || mc.getPlaybackState() == null) return false;
        int s = mc.getPlaybackState().getState();
        return s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_BUFFERING || s == PlaybackState.STATE_CONNECTING;
    }
    static MediaController choose(Context c, List<MediaController> list) {
        String pkg = TrackStore.player(c);
        for (MediaController mc : list) if (playing(mc) && pkg.equals(mc.getPackageName())) return mc;
        for (MediaController mc : list) if (playing(mc)) return mc;
        for (MediaController mc : list) if (pkg.equals(mc.getPackageName())) return mc;
        if (pkg.isEmpty()) for (MediaController mc : list) if (mc.getMetadata()!=null) return mc;
        return null;
    }
    @Override public void onListenerConnected() {
        super.onListenerConnected(); connected = true; manager = getSystemService(MediaSessionManager.class);
        try { manager.addOnActiveSessionsChangedListener(listener, new ComponentName(this, MediaWatcher.class), handler); } catch (RuntimeException ignored) {}
        refresh();
    }
    @Override public void onListenerDisconnected() { cleanup(); super.onListenerDisconnected(); }
    @Override public void onDestroy() { cleanup(); super.onDestroy(); }
    private void cleanup() {
        connected = false; handler.removeCallbacksAndMessages(null);
        if (manager != null) try { manager.removeOnActiveSessionsChangedListener(listener); } catch (RuntimeException ignored) {}
        for (Registration r : registrations.values()) try { r.mc.unregisterCallback(r.cb); } catch (RuntimeException ignored) {}
        registrations.clear(); lastSavedToken=null; lastSavedMetadata=null; Widgets.refreshKind(this, "music");
    }
    @Override public void onNotificationPosted(StatusBarNotification n) { if(n!=null && n.getNotification().extras!=null && n.getNotification().extras.containsKey(android.app.Notification.EXTRA_MEDIA_SESSION)) schedule(); }
    @Override public void onNotificationRemoved(StatusBarNotification n) { if(n!=null && n.getNotification().extras!=null && n.getNotification().extras.containsKey(android.app.Notification.EXTRA_MEDIA_SESSION)) schedule(); }
    private void schedule() { handler.removeCallbacks(task); handler.postDelayed(task, 100); }
    private final class Registration {
        final MediaController mc;
        final MediaController.Callback cb = new MediaController.Callback() {
            @Override public void onMetadataChanged(MediaMetadata data) { schedule(); }
            @Override public void onPlaybackStateChanged(PlaybackState state) { schedule(); }
            @Override public void onSessionDestroyed() { schedule(); }
        };
        Registration(MediaController c) { mc=c; mc.registerCallback(cb,handler); }
    }
    private void refresh() {
        if (!connected) return;
        List<MediaController> list=sessions(this);
        Set<MediaSession.Token> active=new HashSet<>();
        for (MediaController mc:list) {
            MediaSession.Token token=mc.getSessionToken(); active.add(token);
            if (!registrations.containsKey(token)) try { registrations.put(token,new Registration(mc)); } catch (RuntimeException ignored) {}
        }
        Iterator<Map.Entry<MediaSession.Token,Registration>> it=registrations.entrySet().iterator();
        while(it.hasNext()) { Map.Entry<MediaSession.Token,Registration> e=it.next(); if(!active.contains(e.getKey())) { try { e.getValue().mc.unregisterCallback(e.getValue().cb); } catch (RuntimeException ignored) {} it.remove(); } }
        MediaController mc=choose(this,list);
        if (mc!=null) {
            MediaMetadata metadata=mc.getMetadata();
            if (metadata!=null && (!mc.getSessionToken().equals(lastSavedToken) || metadata!=lastSavedMetadata || TrackStore.title(this).isEmpty())) {
                if (TrackStore.save(this,mc.getPackageName(),metadata)) { lastSavedToken=mc.getSessionToken(); lastSavedMetadata=metadata; }
            }
        }
        // Never clear persisted data on pause, missing metadata, notification removal or session death.
        Widgets.refreshKind(this, "music");
    }
}
