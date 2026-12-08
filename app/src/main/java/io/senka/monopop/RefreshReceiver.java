package io.senka.monopop;
import android.content.*;
public final class RefreshReceiver extends BroadcastReceiver { public void onReceive(Context c,Intent i){Widgets.refreshAll(c);} }
