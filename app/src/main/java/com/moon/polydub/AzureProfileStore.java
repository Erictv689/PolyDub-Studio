package com.moon.polydub;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

public final class AzureProfileStore {
    public static final class Profile {
        public final String id,name,region; public final long monthlyLimit;
        Profile(String id,String name,String region,long monthlyLimit){this.id=id;this.name=name;this.region=region;this.monthlyLimit=monthlyLimit;}
    }
    private static final String PREF="azure_profiles",LIST="profiles",ACTIVE="active";
    public List<Profile> list(Context c){ArrayList<Profile> out=new ArrayList<>();try{JSONArray a=new JSONArray(c.getSharedPreferences(PREF,0).getString(LIST,"[]"));for(int i=0;i<a.length();i++){JSONObject p=a.getJSONObject(i);out.add(new Profile(p.getString("id"),p.getString("name"),p.optString("region","southeastasia"),p.optLong("monthlyLimit",500000)));}}catch(Exception ignored){}return out;}
    public Profile add(Context c,String name,String region,long monthlyLimit){String id=Long.toString(System.currentTimeMillis());List<Profile> all=list(c);Profile p=new Profile(id,name,region,monthlyLimit);all.add(p);write(c,all);active(c,id);return p;}
    public void update(Context c,String id,String name,String region,long monthlyLimit){List<Profile> all=list(c);ArrayList<Profile> next=new ArrayList<>();for(Profile p:all)next.add(p.id.equals(id)?new Profile(id,name,region,monthlyLimit):p);write(c,next);}
    public void remove(Context c,String id){List<Profile> all=list(c);all.removeIf(p->p.id.equals(id));write(c,all);if(id.equals(active(c)))active(c,all.isEmpty()?"":all.get(0).id);}
    public String active(Context c){return c.getSharedPreferences(PREF,0).getString(ACTIVE,"");}
    public void active(Context c,String id){c.getSharedPreferences(PREF,0).edit().putString(ACTIVE,id).apply();}
    private void write(Context c,List<Profile> all){JSONArray a=new JSONArray();for(Profile p:all){try{a.put(new JSONObject().put("id",p.id).put("name",p.name).put("region",p.region).put("monthlyLimit",p.monthlyLimit));}catch(Exception ignored){}}c.getSharedPreferences(PREF,0).edit().putString(LIST,a.toString()).apply();}
}
