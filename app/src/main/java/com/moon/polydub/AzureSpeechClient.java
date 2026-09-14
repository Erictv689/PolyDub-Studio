package com.moon.polydub;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class AzureSpeechClient {
    public static final class Voice {
        public final String shortName,displayName,locale,gender,voiceType,speakerProfileId;
        public final ArrayList<String> styles=new ArrayList<>();
        Voice(JSONObject j){shortName=j.optString("ShortName");displayName=j.optString("LocalName",j.optString("DisplayName",shortName));locale=j.optString("Locale");gender=j.optString("Gender");voiceType=model(shortName,j.optString("VoiceType"));speakerProfileId=j.optString("speakerProfileId");JSONArray a=j.optJSONArray("StyleList");if(a!=null)for(int i=0;i<a.length();i++)styles.add(a.optString(i));}
        public static Voice personal(String name,String locale,String speaker){try{return new Voice(new JSONObject().put("ShortName","DragonLatestNeural").put("LocalName",name).put("Locale",locale).put("Gender","Personal").put("VoiceType","Personal Voice").put("speakerProfileId",speaker));}catch(Exception e){throw new IllegalArgumentException(e);}}
        private static String model(String n,String type){if(n.contains("MAI-Voice"))return "MAI Voice";if(n.toLowerCase(Locale.ROOT).contains("dragonhd"))return "Dragon HD";return type.isBlank()?"Neural":type;}
        @Override public String toString(){return displayName+" • "+locale+" • "+gender+" • "+voiceType;}
    }
    public static final class Settings {public double speed=1,pitch=0,volume=100,styleDegree=1;public String style="Mặc định";}
    private final String key,region;
    public AzureSpeechClient(String key,String region){this.key=key.trim();this.region=region.trim().toLowerCase(Locale.ROOT);}
    public List<Voice> voices() throws Exception {HttpURLConnection c=get("/cognitiveservices/voices/list");JSONArray a=new JSONArray(read(c));ArrayList<Voice> out=new ArrayList<>();for(int i=0;i<a.length();i++)out.add(new Voice(a.getJSONObject(i)));out.sort(Comparator.comparing(v->v.locale+v.displayName));return out;}
    public File speech(File dir,int index,String text,Voice voice,Settings s)throws Exception{HttpURLConnection c=post("/cognitiveservices/v1");c.setRequestProperty("Content-Type","application/ssml+xml; charset=utf-8");c.setRequestProperty("X-Microsoft-OutputFormat","audio-24khz-160kbitrate-mono-mp3");String body=ssml(text,voice,s);try(OutputStream o=c.getOutputStream()){o.write(body.getBytes(StandardCharsets.UTF_8));}int code=c.getResponseCode();if(code<200||code>=300)throw new IOException(error(c,code));File f=new File(dir,String.format(Locale.US,"azure_%04d.mp3",index));try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(f)){in.transferTo(out);}return f;}
    private String ssml(String text,Voice voice,Settings s){String content="<prosody rate=\""+String.format(Locale.US,"%.2f",s.speed)+"\">"+xml(text)+"</prosody>";if(!voice.speakerProfileId.isBlank())content="<mstts:ttsembedding speakerProfileId=\""+xml(voice.speakerProfileId)+"\">"+content+"</mstts:ttsembedding>";else{content="<prosody rate=\""+String.format(Locale.US,"%.2f",s.speed)+"\" pitch=\""+String.format(Locale.US,"%+.0f%%",s.pitch)+"\" volume=\""+String.format(Locale.US,"%.0f",s.volume)+"\">"+xml(text)+"</prosody>";if(!"Mặc định".equals(s.style)&&voice.styles.contains(s.style))content="<mstts:express-as style=\""+xml(s.style)+"\" styledegree=\""+String.format(Locale.US,"%.2f",s.styleDegree)+"\">"+content+"</mstts:express-as>";}return "<speak version=\"1.0\" xmlns=\"http://www.w3.org/2001/10/synthesis\" xmlns:mstts=\"http://www.w3.org/2001/mstts\" xml:lang=\""+xml(voice.locale)+"\"><voice name=\""+xml(voice.shortName)+"\">"+content+"</voice></speak>";}
    private HttpURLConnection get(String path)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL("https://"+region+".tts.speech.microsoft.com"+path).openConnection();base(c);return c;}
    private HttpURLConnection post(String path)throws Exception{HttpURLConnection c=get(path);c.setRequestMethod("POST");c.setDoOutput(true);return c;}
    private void base(HttpURLConnection c){c.setRequestProperty("Ocp-Apim-Subscription-Key",key);c.setRequestProperty("User-Agent","PolyDubStudio/2.4");c.setConnectTimeout(30000);c.setReadTimeout(300000);}
    private static String read(HttpURLConnection c)throws Exception{int code=c.getResponseCode();if(code<200||code>=300)throw new IOException(error(c,code));try(InputStream in=c.getInputStream()){return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}
    private static String error(HttpURLConnection c,int code)throws IOException{InputStream e=c.getErrorStream();String d=e==null?"":new String(e.readAllBytes(),StandardCharsets.UTF_8);return "Azure Speech "+code+(d.isBlank()?"":": "+d);}
    private static String xml(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");}
}
