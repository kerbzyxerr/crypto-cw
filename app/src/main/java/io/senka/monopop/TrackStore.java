package io.senka.monopop;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadata;
import android.util.AtomicFile;
import android.util.LruCache;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.MessageDigest;

/** A committed metadata pointer always refers to a complete, atomically written cover. */
final class TrackStore {
    private static final LruCache<String,Bitmap> COVERS=new LruCache<>(2);
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("last_track",Context.MODE_PRIVATE);}
    static String title(Context c){if(DesignLab.scenario(c)!=null)return DesignLab.fixtureText(c,"musicTitle");return prefs(c).getString("title","");}
    static String artist(Context c){if(DesignLab.scenario(c)!=null)return DesignLab.fixtureText(c,"musicArtist");return prefs(c).getString("artist","");}
    static String player(Context c){return prefs(c).getString("player","");}
    private static File coverFile(Context c,String key){return new File(c.getFilesDir(),"cover-"+key+".png");}
    static String first(String... values){for(String s:values)if(s!=null&&!s.trim().isEmpty())return s;return "";}
    static synchronized boolean save(Context c,String pkg,MediaMetadata m){
        if(m==null)return false;
        String title=first(m.getString(MediaMetadata.METADATA_KEY_TITLE),m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE));
        if(title.isEmpty())return false;
        String artist=first(m.getString(MediaMetadata.METADATA_KEY_ARTIST),m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),m.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE));
        Bitmap art=m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if(art==null)art=m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if(art==null)art=m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        String old=prefs(c).getString("cover_key","");
        String next=old;
        if(art!=null&&!art.isRecycled()&&art.getWidth()>0&&art.getHeight()>0){
            try {
                float scale=Math.min(1f,512f/Math.max(art.getWidth(),art.getHeight()));
                Bitmap small=Bitmap.createScaledBitmap(art,Math.max(1,Math.round(art.getWidth()*scale)),
                    Math.max(1,Math.round(art.getHeight()*scale)),true);
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                if(!small.compress(Bitmap.CompressFormat.PNG,100,bytes))throw new IllegalStateException("PNG");
                byte[] png=bytes.toByteArray();
                byte[] hash=MessageDigest.getInstance("SHA-256").digest(png);
                StringBuilder hex=new StringBuilder();for(int i=0;i<12;i++)hex.append(String.format("%02x",hash[i]&255));
                next=hex.toString();
                File file=coverFile(c,next);
                if(!file.exists()){
                    AtomicFile atomic=new AtomicFile(file);FileOutputStream stream=null;
                    try{stream=atomic.startWrite();stream.write(png);atomic.finishWrite(stream);}
                    catch(Exception failure){if(stream!=null)atomic.failWrite(stream);throw failure;}
                }
                COVERS.put(next,small);
            }catch(Exception ignored){next=old;}
        }
        boolean committed=prefs(c).edit().putString("title",title).putString("artist",artist)
            .putString("player",pkg==null?"":pkg).putString("cover_key",next).commit();
        if(committed&&!old.isEmpty()&&!old.equals(next))coverFile(c,old).delete();
        return committed;
    }
    static synchronized Bitmap cover(Context c){
        if(DesignLab.scenario(c)!=null)return null;
        String key=prefs(c).getString("cover_key","");
        if(!key.isEmpty()){
            Bitmap cached=COVERS.get(key);if(cached!=null&&!cached.isRecycled())return cached;
            try(FileInputStream in=new FileInputStream(coverFile(c,key))){Bitmap bitmap=BitmapFactory.decodeStream(in);
                if(bitmap!=null)COVERS.put(key,bitmap);return bitmap;}catch(Exception ignored){}
        }
        try(FileInputStream in=new FileInputStream(new File(c.getFilesDir(),"cover.png"))){return BitmapFactory.decodeStream(in);}
        catch(Exception ignored){return null;}
    }
    static synchronized void clear(Context c){
        COVERS.evictAll();
        for(File f:c.getFilesDir().listFiles()==null?new File[0]:c.getFilesDir().listFiles())
            if(f.getName().startsWith("cover-")&&f.getName().endsWith(".png"))f.delete();
        new File(c.getFilesDir(),"cover.png").delete();prefs(c).edit().clear().commit();
    }
}
