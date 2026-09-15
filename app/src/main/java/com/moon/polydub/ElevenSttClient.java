package com.moon.polydub;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class ElevenSttClient {
    public static final class Result {
        public final String languageCode;
        public final ArrayList<Segment> segments;
        Result(String languageCode, ArrayList<Segment> segments){this.languageCode=languageCode;this.segments=segments;}
    }
    private final String key;
    public ElevenSttClient(String key){this.key=key.trim();}

    public Result transcribe(File media) throws Exception {
        String boundary="----PolyDubScribe"+System.currentTimeMillis();
        HttpURLConnection c=(HttpURLConnection)new URL("https://api.elevenlabs.io/v1/speech-to-text").openConnection();
        c.setRequestMethod("POST");c.setDoOutput(true);c.setChunkedStreamingMode(1024*1024);
        c.setConnectTimeout(30000);c.setReadTimeout(30*60*1000);
        c.setRequestProperty("xi-api-key",key);
        c.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
        try(OutputStream out=new BufferedOutputStream(c.getOutputStream())){
            field(out,boundary,"model_id","scribe_v2");
            field(out,boundary,"timestamps_granularity","word");
            field(out,boundary,"tag_audio_events","false");
            field(out,boundary,"diarize","true");
            out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\""+safe(media.getName())+"\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            try(InputStream in=new BufferedInputStream(new FileInputStream(media))){in.transferTo(out);}
            out.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));
        }
        int code=c.getResponseCode();
        if(code<200||code>=300)throw new IOException(error(c,code));
        JSONObject json;
        try(InputStream in=c.getInputStream()){json=new JSONObject(new String(in.readAllBytes(),StandardCharsets.UTF_8));}
        return new Result(json.optString("language_code",""),toSegments(json.optJSONArray("words")));
    }
    private static ArrayList<Segment> toSegments(JSONArray words){
        ArrayList<Segment> out=new ArrayList<>();if(words==null)return out;
        StringBuilder text=new StringBuilder();double start=-1,end=0;String speaker="";
        for(int i=0;i<words.length();i++){
            JSONObject w=words.optJSONObject(i);if(w==null||!"word".equals(w.optString("type")))continue;
            String value=w.optString("text","").trim();if(value.isBlank())continue;
            double ws=w.optDouble("start",end),we=w.optDouble("end",ws+.2);String sp=w.optString("speaker_id","");
            boolean speakerChanged=!speaker.isBlank()&&!sp.isBlank()&&!speaker.equals(sp);
            if(start<0)start=ws;
            if(speakerChanged&&!text.isEmpty()){add(out,start,end,text.toString());text.setLength(0);start=ws;}
            if(text.length()>0&&!value.matches("^[,.;:!?…%)\\]}]+$"))text.append(' ');
            text.append(value);end=we;if(!sp.isBlank())speaker=sp;
            boolean sentence=value.matches(".*[.!?…]$");
            if((sentence&&end-start>=1.0)||end-start>=7.0||text.length()>=110){add(out,start,end,text.toString());text.setLength(0);start=-1;}
        }
        if(!text.isEmpty())add(out,start,end,text.toString());
        return out;
    }
    private static void add(ArrayList<Segment> out,double start,double end,String text){String clean=text.trim();if(!clean.isBlank())out.add(new Segment(Math.max(0,start),Math.max(start+.2,end),clean));}
    private static void field(OutputStream out,String b,String n,String v)throws IOException{out.write(("--"+b+"\r\nContent-Disposition: form-data; name=\""+n+"\"\r\n\r\n"+v+"\r\n").getBytes(StandardCharsets.UTF_8));}
    private static String safe(String s){return s.replaceAll("[^A-Za-z0-9._-]","_");}
    private static String error(HttpURLConnection c,int code)throws IOException{InputStream e=c.getErrorStream();String d=e==null?"":new String(e.readAllBytes(),StandardCharsets.UTF_8);try{Object detail=new JSONObject(d).opt("detail");if(detail instanceof JSONObject)d=((JSONObject)detail).optString("message",d);}catch(Exception ignored){}return "ElevenLabs STT "+code+": "+d;}
}
