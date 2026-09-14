package com.moon.polydub;
import org.json.*;import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.util.*;
public final class VbeeClient{
 public static final class Voice{public final String code,name,language,gender,ownership;public final double factor;public final boolean realtime;Voice(JSONObject j){code=j.optString("code");name=j.optString("name",code);language=j.optString("language_code");gender=j.optString("gender");ownership=j.optString("voice_ownership",j.optString("voiceOwnership","VBEE"));factor=j.optDouble("credit_factor",1);realtime=isRealtimeCode(code);}public String toString(){return language+" • "+name+" • "+gender+" • "+ownership+" • x"+String.format(Locale.US,"%.1f",factor)+(realtime?" • Realtime":" • Batch");}}
 public static final class Settings{public double speed=1;public int bitrate=128,sampleRate=48000;}
 private final String appId,token;public VbeeClient(String a,String t){appId=a.trim();token=t.trim();}
 public List<Voice> voices()throws Exception{ArrayList<Voice>o=new ArrayList<>();String cursor="";do{String u="https://vbee.vn/api/public/v1/voices?limit=100"+(cursor.isBlank()?"":"&cursor="+URLEncoder.encode(cursor,StandardCharsets.UTF_8));JSONObject result=new JSONObject(readText(get(u))).getJSONObject("result");JSONArray a=result.optJSONArray("voices");if(a!=null)for(int i=0;i<a.length();i++)o.add(new Voice(a.getJSONObject(i)));JSONObject pagination=result.optJSONObject("pagination");
 String next=pagination==null?"":pagination.optString("next_cursor","");
 boolean hasNext=pagination!=null&&pagination.optBoolean("has_next_page",false);
 if(!hasNext||next.equals(cursor))next="";cursor=next;}while(!cursor.isBlank());o.sort(Comparator.comparing(v->v.language+v.name));return o;}
 private static boolean isRealtimeCode(String code){
  // Vbee Realtime API currently documents exactly these voice codes. Do not infer from display names.
  return Set.of(
   "hn_female_ngochuyen_full_48k-fhg",
   "sg_female_tuongvy_call_44k-fhg",
   "hn_female_maiphuong_vdts_48k-fhg",
   "sg_female_lantrinh_vdts_48k-fhg",
   "sg_female_thaotrinh_full_48k-fhg"
  ).contains(code);
 }
 public File speech(File dir,int index,String text,Voice v,Settings s)throws Exception{if(!v.realtime)throw new IOException("Voice Vbee này thuộc Batch API và cần máy chủ callback. Hãy chọn voice có nhãn Realtime.");if(text.codePointCount(0,text.length())>300)throw new IOException("Vbee Realtime giới hạn 300 ký tự cho mỗi đoạn. Hãy chia nhỏ đoạn phụ đề này.");HttpURLConnection c=(HttpURLConnection)new URL("https://api.vbee.vn/v1/tts").openConnection();base(c);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");JSONObject body=new JSONObject().put("text",text).put("voiceCode",v.code).put("mode","sync").put("outputFormat","mp3").put("bitrate",s.bitrate).put("speed",s.speed).put("sampleRate",s.sampleRate);try(OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes(StandardCharsets.UTF_8));}int code=c.getResponseCode();if(code<200||code>=300)throw new IOException(error(c,code));File f=new File(dir,String.format(Locale.US,"vbee_%04d.mp3",index));try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(f)){in.transferTo(out);}return f;}
 private HttpURLConnection get(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();base(c);return c;}private void base(HttpURLConnection c){c.setRequestProperty("Authorization","Bearer "+token);c.setRequestProperty("App-Id",appId);c.setConnectTimeout(30000);c.setReadTimeout(300000);}private static String readText(HttpURLConnection c)throws Exception{int n=c.getResponseCode();if(n<200||n>=300)throw new IOException(error(c,n));try(InputStream in=c.getInputStream()){return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}private static String error(HttpURLConnection c,int n)throws IOException{InputStream e=c.getErrorStream();String d=e==null?"":new String(e.readAllBytes(),StandardCharsets.UTF_8);return "Vbee "+n+(d.isBlank()?"":": "+d);}
}
