package io.senka.monopop;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.MediaMetadata;
import android.util.AtomicFile;
import java.io.*;

final class TrackStore {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("last_track", Context.MODE_PRIVATE); }
    static String title(Context c) { return prefs(c).getString("title", ""); }
    static String artist(Context c) { return prefs(c).getString("artist", ""); }
    static String player(Context c) { return prefs(c).getString("player", ""); }
    private static AtomicFile artFile(Context c) { return new AtomicFile(new File(c.getFilesDir(), "cover.png")); }
    static String first(String... values) { for (String s : values) if (s != null && !s.trim().isEmpty()) return s; return ""; }
    static synchronized boolean save(Context c, String pkg, MediaMetadata m) {
        if (m == null) return false;
        String title = first(m.getString(MediaMetadata.METADATA_KEY_TITLE), m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE));
        if (title.isEmpty()) return false;
        String artist = first(m.getString(MediaMetadata.METADATA_KEY_ARTIST), m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST), m.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE));
        boolean changed = !title.equals(title(c)) || !artist.equals(artist(c)) || !pkg.equals(player(c));
        Bitmap art = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (art == null) art = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (art == null) art = m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        if (art != null && !art.isRecycled() && art.getWidth() > 0 && art.getHeight() > 0) {
            float scale = Math.min(1f, 512f / Math.max(art.getWidth(), art.getHeight()));
            Bitmap small = Bitmap.createScaledBitmap(art, Math.max(1, Math.round(art.getWidth()*scale)), Math.max(1, Math.round(art.getHeight()*scale)), true);
            AtomicFile f = artFile(c); FileOutputStream out = null;
            try { out = f.startWrite(); if (!small.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("PNG"); f.finishWrite(out); }
            catch (Exception e) { if (out != null) f.failWrite(out); if (changed) f.delete(); }
        } else if (changed) { artFile(c).delete(); }
        prefs(c).edit().putString("title",title).putString("artist",artist).putString("player",pkg).commit();
        return true;
    }
    static synchronized Bitmap cover(Context c) {
        try (FileInputStream in = artFile(c).openRead()) { return BitmapFactory.decodeStream(in); }
        catch (Exception ignored) { return null; }
    }
    static synchronized void clear(Context c) { artFile(c).delete(); prefs(c).edit().clear().commit(); }
}
