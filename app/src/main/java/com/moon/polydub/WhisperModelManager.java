package com.moon.polydub;

import android.content.Context;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;

public final class WhisperModelManager {
    public interface Progress { void update(int percent,String message); }
    public static final String[] NAMES={"tiny","base","small"};
    private static final long[] SIZES={77691713L,147964211L,487601967L};
    private static final String[] SHA1={
        "bd577a113a864445d4c299885e0cb97d4ba92b5f",
        "465707469ff3a37a2b9b8d8f89f2f99de7299dac",
        "55356645c2b361a969dfd0ef2c5a50d530afd8d5"
    };
    private WhisperModelManager(){}

    public static File modelFile(Context c,String name){return new File(new File(c.getFilesDir(),"whisper-models"),"ggml-"+safe(name)+".bin");}
    public static boolean installed(Context c,String name){File f=modelFile(c,name);int i=index(name);return f.isFile()&&f.length()==SIZES[i];}
    public static long expectedSize(String name){return SIZES[index(name)];}
    public static void delete(Context c,String name){File f=modelFile(c,name);if(f.exists())f.delete();File p=new File(f.getPath()+".part");if(p.exists())p.delete();}

    public static File ensure(Context c,String name,Progress progress) throws Exception {
        int idx=index(name);File target=modelFile(c,name);target.getParentFile().mkdirs();
        if(target.isFile()&&target.length()==SIZES[idx]){
            if(sha1(target).equals(SHA1[idx]))return target;
            target.delete();
        }
        File part=new File(target.getPath()+".part");long existing=part.isFile()?part.length():0;
        URL url=new URL("https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-"+safe(name)+".bin?download=true");
        HttpURLConnection connection=(HttpURLConnection)url.openConnection();
        connection.setConnectTimeout(20000);connection.setReadTimeout(30000);connection.setInstanceFollowRedirects(true);
        if(existing>0)connection.setRequestProperty("Range","bytes="+existing+"-");
        int code=connection.getResponseCode();
        boolean append=existing>0&&code==206;if(!append)existing=0;
        if(code!=200&&code!=206)throw new IOException("Không tải được model Whisper: HTTP "+code);
        try(InputStream in=new BufferedInputStream(connection.getInputStream());OutputStream out=new BufferedOutputStream(new FileOutputStream(part,append))){
            byte[] buffer=new byte[128*1024];long done=existing;int n,last=-1;
            while((n=in.read(buffer))>=0){out.write(buffer,0,n);done+=n;int pct=(int)Math.min(99,done*100/SIZES[idx]);if(pct!=last){last=pct;progress.update(pct,"Đang tải Whisper "+name+" • "+pct+"%");}}
        }finally{connection.disconnect();}
        if(part.length()!=SIZES[idx])throw new IOException("Model tải chưa đủ ("+part.length()+"/"+SIZES[idx]+" byte). Có thể bấm lại để tiếp tục.");
        progress.update(99,"Đang kiểm tra model Whisper…");
        if(!sha1(part).equals(SHA1[idx])){part.delete();throw new IOException("Model Whisper sai checksum, đã xóa file lỗi");}
        if(!part.renameTo(target))throw new IOException("Không thể hoàn tất model Whisper");
        progress.update(100,"Model Whisper "+name+" đã sẵn sàng");return target;
    }
    private static int index(String n){for(int i=0;i<NAMES.length;i++)if(NAMES[i].equals(n))return i;throw new IllegalArgumentException("Model không hỗ trợ: "+n);}
    private static String safe(String n){index(n);return n;}
    private static String sha1(File file)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-1");try(InputStream in=new BufferedInputStream(new FileInputStream(file))){byte[] b=new byte[128*1024];int n;while((n=in.read(b))>0)d.update(b,0,n);}StringBuilder s=new StringBuilder();for(byte x:d.digest())s.append(String.format(Locale.US,"%02x",x));return s.toString();}
}
