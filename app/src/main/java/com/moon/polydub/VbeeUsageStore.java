package com.moon.polydub;
import android.content.Context;import java.text.SimpleDateFormat;import java.util.*;
public final class VbeeUsageStore{private String slot(String id){return new SimpleDateFormat("yyyyMM",Locale.US).format(new Date())+"_"+id;}public long get(Context c,String id){return c.getSharedPreferences("vbee_local_usage",0).getLong(slot(id),0);}public void add(Context c,String id,long n){String s=slot(id);c.getSharedPreferences("vbee_local_usage",0).edit().putLong(s,Math.max(0,get(c,id)+n)).apply();}}
