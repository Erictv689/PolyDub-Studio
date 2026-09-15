package com.moon.polydub;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.*;
import java.util.List;

public final class OnDeviceTranslator {
    private OnDeviceTranslator(){}
    public static void translate(List<Segment> segments,String sourceTag,String targetTag)throws Exception{
        String source=TranslateLanguage.fromLanguageTag(normalize(sourceTag));
        String target=TranslateLanguage.fromLanguageTag(normalize(targetTag));
        if(source==null)throw new IllegalArgumentException("ML Kit chưa hỗ trợ ngôn ngữ nguồn: "+sourceTag);
        if(target==null)throw new IllegalArgumentException("ML Kit chưa hỗ trợ ngôn ngữ đích: "+targetTag);
        if(source.equals(target)){for(Segment s:segments)s.translated=s.source;return;}
        TranslatorOptions options=new TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build();
        Translator translator=Translation.getClient(options);
        try{
            Tasks.await(translator.downloadModelIfNeeded(new DownloadConditions.Builder().build()));
            for(Segment s:segments)s.translated=Tasks.await(translator.translate(s.source));
        }finally{translator.close();}
    }
    private static String normalize(String tag){if(tag==null)return "";String x=tag.toLowerCase(java.util.Locale.ROOT);if(x.startsWith("zh"))return TranslateLanguage.CHINESE;return x.contains("-")?x.substring(0,x.indexOf('-')):x;}
}
