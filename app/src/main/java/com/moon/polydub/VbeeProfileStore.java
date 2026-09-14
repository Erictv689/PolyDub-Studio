package com.moon.polydub;
import android.content.Context;
import org.json.*;
import java.util.*;
public final class VbeeProfileStore{
 public static final class Profile{public final String id,name,appId;public final long limit;Profile(String i,String n,String a,long l){id=i;name=n;appId=a;limit=l;}}
 private static final String PREF="vbee_profiles",LIST="profiles",ACTIVE="active";
 public List<Profile> list(Context c){ArrayList<Profile> o=new ArrayList<>();try{JSONArray a=new JSONArray(c.getSharedPreferences(PREF,0).getString(LIST,"[]"));for(int i=0;i<a.length();i++){JSONObject p=a.getJSONObject(i);o.add(new Profile(p.getString("id"),p.getString("name"),p.getString("appId"),p.optLong("limit",100000)));}}catch(Exception ignored){}return o;}
 public Profile add(Context c,String n,String app,long l){Profile p=new Profile(Long.toString(System.currentTimeMillis()),n,app,l);List<Profile>a=list(c);a.add(p);write(c,a);active(c,p.id);return p;}
 public void update(Context c,String id,String n,String app,long l){List<Profile>a=list(c);ArrayList<Profile>o=new ArrayList<>();for(Profile p:a)o.add(p.id.equals(id)?new Profile(id,n,app,l):p);write(c,o);}
 public void remove(Context c,String id){List<Profile>a=list(c);a.removeIf(p->p.id.equals(id));write(c,a);if(id.equals(active(c)))active(c,a.isEmpty()?"":a.get(0).id);}
 public String active(Context c){return c.getSharedPreferences(PREF,0).getString(ACTIVE,"");}public void active(Context c,String id){c.getSharedPreferences(PREF,0).edit().putString(ACTIVE,id).apply();}
 private void write(Context c,List<Profile>a){JSONArray j=new JSONArray();for(Profile p:a)try{j.put(new JSONObject().put("id",p.id).put("name",p.name).put("appId",p.appId).put("limit",p.limit));}catch(Exception ignored){}c.getSharedPreferences(PREF,0).edit().putString(LIST,j.toString()).apply();}
}
