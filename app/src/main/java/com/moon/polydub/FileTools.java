package com.moon.polydub;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.content.ContentValues;
import android.provider.OpenableColumns;
import android.database.Cursor;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class FileTools {
    private FileTools() {}

    public static File copyToCache(Context c, Uri uri, String name) throws IOException {
        File out = new File(c.getCacheDir(), name);
        try (InputStream in = c.getContentResolver().openInputStream(uri); OutputStream os = new FileOutputStream(out)) {
            if (in == null) throw new IOException("Không mở được video");
            byte[] b = new byte[1024 * 256]; int n;
            while ((n = in.read(b)) >= 0) os.write(b, 0, n);
        }
        return out;
    }
    public static File copyAudioToCache(Context c,Uri uri,String prefix)throws IOException{String original="audio.wav";try(Cursor cur=c.getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(cur!=null&&cur.moveToFirst())original=cur.getString(0);}String ext=".wav";int dot=original==null?-1:original.lastIndexOf('.');if(dot>=0&&dot<original.length()-1)ext=original.substring(dot).replaceAll("[^A-Za-z0-9.]","");return copyToCache(c,uri,prefix+ext.toLowerCase(Locale.ROOT));}

    public static String srt(java.util.List<Segment> segments, boolean translated) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < segments.size(); i++) {
            Segment s = segments.get(i);
            b.append(i + 1).append('\n').append(ts(s.start)).append(" --> ").append(ts(s.end)).append('\n')
                    .append(translated ? s.translated : s.source).append("\n\n");
        }
        return b.toString();
    }

    public static String transcript(java.util.List<Segment> segments) {
        StringBuilder b = new StringBuilder();
        for (Segment s : segments) b.append('[').append(shortTs(s.start)).append(" - ").append(shortTs(s.end)).append("]\n")
                .append("Gốc: ").append(s.source).append("\nDịch: ").append(s.translated).append("\n\n");
        return b.toString();
    }

    public static File write(Context c, String name, String text) throws IOException {
        File f = new File(c.getCacheDir(), name);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) { w.write(text); }
        return f;
    }

    public static Uri publish(Context c, File source, String displayName, String mime, boolean video) throws IOException {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, displayName);
        values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        boolean audio = mime.startsWith("audio/");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, (video ? Environment.DIRECTORY_MOVIES : audio ? Environment.DIRECTORY_MUSIC : Environment.DIRECTORY_DOCUMENTS) + "/PolyDub Studio");
        Uri collection = video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : audio ? MediaStore.Audio.Media.EXTERNAL_CONTENT_URI : MediaStore.Files.getContentUri("external");
        Uri target = c.getContentResolver().insert(collection, values);
        if (target == null) throw new IOException("Không tạo được file xuất");
        try (InputStream in = new FileInputStream(source); OutputStream out = c.getContentResolver().openOutputStream(target)) {
            if (out == null) throw new IOException("Không ghi được file xuất");
            byte[] buf = new byte[1024 * 256]; int n; while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
        }
        return target;
    }

    private static String ts(double sec) {
        long ms = Math.max(0, Math.round(sec * 1000));
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", ms/3600000, (ms/60000)%60, (ms/1000)%60, ms%1000);
    }
    private static String shortTs(double sec) {
        long s = Math.max(0, Math.round(sec));
        return String.format(Locale.US, "%02d:%02d", s/60, s%60);
    }
}
