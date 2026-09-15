package com.moon.polydub;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.util.ArrayList;

public final class WhisperNative {
    static { System.loadLibrary("polydub_whisper"); }
    private WhisperNative() {}
    private static native String nativeTranscribe(String modelPath, float[] pcm, int threads) throws IOException;

    public static Result transcribe(File model, File wav) throws Exception {
        float[] samples=readPcm16Wav(wav);
        int threads=Math.max(2,Math.min(6,Runtime.getRuntime().availableProcessors()-1));
        JSONObject json=new JSONObject(nativeTranscribe(model.getAbsolutePath(),samples,threads));
        ArrayList<Segment> segments=new ArrayList<>();
        JSONArray values=json.getJSONArray("segments");
        for(int i=0;i<values.length();i++){
            JSONObject x=values.getJSONObject(i);
            String text=x.getString("text").trim();
            if(!text.isEmpty())segments.add(new Segment(x.getDouble("start"),x.getDouble("end"),text,text));
        }
        return new Result(json.optString("language","auto"),segments);
    }

    private static float[] readPcm16Wav(File file) throws Exception {
        try(RandomAccessFile in=new RandomAccessFile(file,"r")){
            if(in.length()<44)throw new IOException("Audio PCM không hợp lệ");
            byte[] id=new byte[4];in.readFully(id);
            if(!new String(id,"US-ASCII").equals("RIFF"))throw new IOException("Whisper yêu cầu WAV PCM");
            in.seek(12);long dataOffset=-1,dataSize=-1;
            while(in.getFilePointer()+8<=in.length()){
                in.readFully(id);long size=Integer.toUnsignedLong(Integer.reverseBytes(in.readInt()));
                String chunk=new String(id,"US-ASCII");
                if("data".equals(chunk)){dataOffset=in.getFilePointer();dataSize=Math.min(size,in.length()-dataOffset);break;}
                in.seek(Math.min(in.length(),in.getFilePointer()+size+(size&1)));
            }
            if(dataOffset<0||dataSize<2)throw new IOException("Không tìm thấy dữ liệu PCM");
            if(dataSize>Integer.MAX_VALUE*2L)throw new IOException("Video quá dài để xử lý trên thiết bị");
            int count=(int)(dataSize/2);float[] out=new float[count];in.seek(dataOffset);
            byte[] buffer=new byte[8192];int index=0,remaining=(int)dataSize;
            while(remaining>0){int n=in.read(buffer,0,Math.min(buffer.length,remaining));if(n<0)break;for(int p=0;p+1<n;p+=2){short v=(short)((buffer[p]&255)|(buffer[p+1]<<8));out[index++]=v/32768f;}remaining-=n;}
            if(index==out.length)return out;
            float[] trimmed=new float[index];System.arraycopy(out,0,trimmed,0,index);return trimmed;
        }
    }

    public static final class Result {
        public final String languageCode; public final ArrayList<Segment> segments;
        Result(String languageCode,ArrayList<Segment> segments){this.languageCode=languageCode;this.segments=segments;}
    }
}
