package com.moon.polydub;

import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class AzureUsageStore {
    private static final String PREF="azure_local_usage";
    private String slot(String id){return new SimpleDateFormat("yyyyMM",Locale.US).format(new Date())+"_"+id;}
    public long get(Context c,String id){return c.getSharedPreferences(PREF,0).getLong(slot(id),0);}
    public void add(Context c,String id,long characters){String s=slot(id);long next=Math.max(0,get(c,id)+characters);c.getSharedPreferences(PREF,0).edit().putLong(s,next).apply();}
}
