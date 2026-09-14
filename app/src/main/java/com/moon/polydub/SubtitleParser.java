package com.moon.polydub;

import java.util.*;
import java.util.regex.*;

public final class SubtitleParser {
    private static final Pattern TIME=Pattern.compile("(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{3})\\s*-->\\s*(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{3})");
    private SubtitleParser(){}
    public static List<Segment> parse(String text){
        text=text.replace("\\r","");ArrayList<Segment> out=new ArrayList<>();String[] blocks=text.trim().split("\\n\\s*\\n");
        for(String block:blocks){String[] lines=block.split("\\n");int ti=-1;Matcher m=null;for(int i=0;i<lines.length;i++){m=TIME.matcher(lines[i]);if(m.find()){ti=i;break;}}
            if(ti>=0&&m!=null){StringBuilder b=new StringBuilder();for(int i=ti+1;i<lines.length;i++){if(b.length()>0)b.append(' ');b.append(lines[i].trim());}if(b.length()>0)out.add(new Segment(sec(m,1),sec(m,5),b.toString()));}}
        if(out.isEmpty()){double cursor=0;for(String line:text.split("\\n")){line=line.trim();if(line.isEmpty())continue;double duration=Math.max(1.2,line.length()/13.0);out.add(new Segment(cursor,cursor+duration,line));cursor+=duration+.18;}}
        return out;
    }
    private static double sec(Matcher m,int i){return Integer.parseInt(m.group(i))*3600+Integer.parseInt(m.group(i+1))*60+Integer.parseInt(m.group(i+2))+Integer.parseInt(m.group(i+3))/1000d;}
}
