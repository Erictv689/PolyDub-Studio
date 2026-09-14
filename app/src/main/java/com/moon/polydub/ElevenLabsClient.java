package com.moon.polydub;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class ElevenLabsClient {
    public static final class Voice {
        public final String id,name,category,language,gender,accent,previewUrl;
        Voice(JSONObject v){id=v.optString("voice_id");name=v.optString("name",id);category=v.optString("category","");previewUrl=v.optString("preview_url","");JSONObject l=v.optJSONObject("labels");language=l==null?"":l.optString("language","");gender=l==null?"":l.optString("gender","");accent=l==null?"":l.optString("accent","");}
        @Override public String toString(){StringBuilder m=new StringBuilder();for(String x:new String[]{language,accent,gender,category})if(!x.isBlank()){if(m.length()>0)m.append(" • ");m.append(x);}return name+(m.length()==0?"":" • "+m);}
    }
    public static final class Model {
        public final String id,name;
        public final boolean textToSpeech;
        Model(JSONObject j){id=j.optString("model_id");name=j.optString("name",id);textToSpeech=j.optBoolean("can_do_text_to_speech",false);}
        @Override public String toString(){return name;}
    }
    public static final class Settings {
        public String model = "eleven_flash_v2_5";
        public double stability=.50, similarity=.75, style=0, speed=1;
        public boolean speakerBoost=true;
    }
    public static final class CreditInfo {
        public final int used, limit, remaining;
        public final String tier;
        public final boolean instantVoiceCloning,professionalVoiceCloning;
        CreditInfo(int used,int limit,String tier,boolean ivc,boolean pvc) {
            this.used=used;this.limit=limit;this.remaining=Math.max(0,limit-used);this.tier=tier;
            this.instantVoiceCloning=ivc;this.professionalVoiceCloning=pvc;
        }
    }
    private final String key;
    public ElevenLabsClient(String key) { this.key=key.trim(); }

    public List<Voice> voices() throws Exception {
        ArrayList<Voice> out=new ArrayList<>();String token="";do{String path="/v2/voices?page_size=100"+(token.isBlank()?"":"&next_page_token="+URLEncoder.encode(token,StandardCharsets.UTF_8));JSONObject j=new JSONObject(readText(get(path)));JSONArray a=j.optJSONArray("voices");if(a!=null)for(int i=0;i<a.length();i++)out.add(new Voice(a.getJSONObject(i)));token=j.optBoolean("has_more")?j.optString("next_page_token",""):"";}while(!token.isBlank());
        out.sort(Comparator.comparing(v -> v.name.toLowerCase(Locale.ROOT))); return out;
    }
    public List<Model> models() throws Exception {
        JSONArray a=new JSONArray(readText(get("/v1/models")));ArrayList<Model> out=new ArrayList<>();
        for(int i=0;i<a.length();i++){Model m=new Model(a.getJSONObject(i));if(m.textToSpeech&&!m.id.isBlank())out.add(m);}
        out.sort(Comparator.comparing(m->m.name.toLowerCase(Locale.ROOT)));return out;
    }
    public String createInstantVoice(String name,List<File> files,boolean removeNoise)throws Exception{String boundary="----PolyDub"+System.currentTimeMillis();HttpURLConnection c=(HttpURLConnection)new URL("https://api.elevenlabs.io/v1/voices/add").openConnection();base(c);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);try(OutputStream out=c.getOutputStream()){field(out,boundary,"name",name);field(out,boundary,"remove_background_noise",Boolean.toString(removeNoise));for(File f:files){out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"files[]\"; filename=\""+f.getName()+"\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));try(InputStream in=new FileInputStream(f)){in.transferTo(out);}out.write("\r\n".getBytes(StandardCharsets.UTF_8));}out.write(("--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));}int code=c.getResponseCode();if(code<200||code>=300)throw new IOException(error(c,code));try(InputStream in=c.getInputStream()){return new JSONObject(new String(in.readAllBytes(),StandardCharsets.UTF_8)).getString("voice_id");}}
    private static void field(OutputStream out,String b,String n,String v)throws IOException{out.write(("--"+b+"\r\nContent-Disposition: form-data; name=\""+n+"\"\r\n\r\n"+v+"\r\n").getBytes(StandardCharsets.UTF_8));}
    public CreditInfo credits() throws Exception {
        JSONObject j=new JSONObject(readText(get("/v1/user/subscription")));
        int used=j.optInt("character_count",0), limit=j.optInt("character_limit",0);
        return new CreditInfo(used,limit,j.optString("tier",""),j.optBoolean("can_use_instant_voice_cloning",false),j.optBoolean("can_use_professional_voice_cloning",false));
    }
    public String subscription() throws Exception {
        CreditInfo info=credits();
        return info.limit>0 ? String.format(Locale.US,"Còn %,d • đã dùng %,d / %,d",info.remaining,info.used,info.limit) : "Đã kết nối ElevenLabs";
    }
    public File speech(File dir,int index,String text,String voiceId,Settings s) throws Exception {
        String path="/v1/text-to-speech/"+URLEncoder.encode(voiceId,StandardCharsets.UTF_8)+"?output_format=mp3_44100_128";
        HttpURLConnection c=post(path);
        JSONObject settings=new JSONObject().put("stability",s.stability).put("similarity_boost",s.similarity)
                .put("style",s.style).put("use_speaker_boost",s.speakerBoost).put("speed",s.speed);
        JSONObject body=new JSONObject().put("text",text).put("model_id",s.model).put("voice_settings",settings);
        try(OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes(StandardCharsets.UTF_8));}
        int code=c.getResponseCode();if(code<200||code>=300)throw new IOException(error(c,code));
        File f=new File(dir,String.format(Locale.US,"eleven_%04d.mp3",index));
        try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(f)){in.transferTo(out);} return f;
    }
    private HttpURLConnection get(String path)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL("https://api.elevenlabs.io"+path).openConnection();base(c);return c;}
    private HttpURLConnection post(String path)throws Exception{HttpURLConnection c=get(path);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");return c;}
    private void base(HttpURLConnection c){c.setRequestProperty("xi-api-key",key);c.setConnectTimeout(30000);c.setReadTimeout(300000);}
    private static String readText(HttpURLConnection c)throws Exception{int code=c.getResponseCode();if(code<200||code>=300)throw new IOException(error(c,code));try(InputStream in=c.getInputStream()){return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}
    private static String error(HttpURLConnection c,int code)throws IOException{InputStream e=c.getErrorStream();String d=e==null?"":new String(e.readAllBytes(),StandardCharsets.UTF_8);try{Object detail=new JSONObject(d).opt("detail");if(detail instanceof JSONObject)d=((JSONObject)detail).optString("message",d);else if(detail!=null)d=String.valueOf(detail);}catch(Exception ignored){}return "ElevenLabs "+code+": "+d;}
}
