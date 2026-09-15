package com.moon.polydub;

import android.content.Context;
import com.arthenica.ffmpegkit.FFmpegKit;
import com.arthenica.ffmpegkit.ReturnCode;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MediaEngine {
    private MediaEngine() {}

    public static File extractAudio(Context c, File video) throws Exception {
        File audio = new File(c.getCacheDir(), "speech_input.m4a");
        run("-y -i " + q(video) + " -vn -c:a aac -b:a 64k -ar 16000 -ac 1 " + q(audio));
        if (!audio.exists() || audio.length() == 0) throw new Exception("Không tìm thấy track âm thanh trong video");
        return audio;
    }

    public static File extractWhisperPcm(Context c, File video) throws Exception {
        File audio = new File(c.getCacheDir(), "whisper_input.wav");
        run("-y -i " + q(video) + " -vn -ar 16000 -ac 1 -c:a pcm_s16le " + q(audio));
        if (!audio.exists() || audio.length() <= 44) throw new Exception("Không tách được âm thanh PCM từ video");
        return audio;
    }

    public static File render(Context c, File video, List<Segment> segments, List<File> voices,
                              float originalVolume, boolean burnSubtitles) throws Exception {
        File srt = FileTools.write(c, "translated.srt", FileTools.srt(segments, true));
        File output = new File(c.getCacheDir(), "polydub_export.mp4");
        StringBuilder cmd = new StringBuilder("-y -i ").append(q(video));
        for (File f : voices) cmd.append(" -i ").append(q(f));

        ArrayList<String> mixed = new ArrayList<>();
        StringBuilder filter = new StringBuilder();
        if (originalVolume > 0) {
            filter.append("[0:a]volume=").append(String.format(Locale.US, "%.2f", originalVolume)).append("[original];");
            mixed.add("[original]");
        }
        for (int i = 0; i < voices.size(); i++) {
            long delay = Math.max(0, Math.round(segments.get(i).start * 1000));
            filter.append('[').append(i + 1).append(":a]adelay=").append(delay).append('|').append(delay)
                    .append("[dub").append(i).append("]; ");
            mixed.add("[dub" + i + "]");
        }
        for (String label : mixed) filter.append(label);
        filter.append("amix=inputs=").append(mixed.size()).append(":duration=first:dropout_transition=0,volume=1.4[aout]");
        cmd.append(" -filter_complex \"").append(filter).append("\" -map 0:v:0 -map \"[aout]\"");
        if (burnSubtitles) cmd.append(" -vf \"subtitles=").append(escapeFilter(srt)).append(":force_style='FontName=Roboto,FontSize=18,Outline=2,Shadow=0,MarginV=32'\"");
        cmd.append(" -c:v libx264 -preset veryfast -crf 20 -c:a aac -b:a 192k -movflags +faststart -shortest ").append(q(output));
        run(cmd.toString());
        if (!output.exists() || output.length() == 0) throw new Exception("FFmpeg không tạo được MP4");
        return output;
    }

    public static File joinMp3(Context c, List<File> files) throws Exception {
        if (files.isEmpty()) throw new Exception("Chưa có audio để nối");
        StringBuilder list = new StringBuilder();
        for (File f : files) list.append("file '").append(f.getAbsolutePath().replace("'", "'\\''")).append("'\n");
        File concat = FileTools.write(c, "mp3_concat.txt", list.toString());
        File output = new File(c.getCacheDir(), "polydub_joined.mp3");
        run("-y -f concat -safe 0 -i " + q(concat) + " -c:a libmp3lame -b:a 128k " + q(output));
        if (!output.exists() || output.length() == 0) throw new Exception("Không nối được MP3");
        return output;
    }

    private static void run(String command) throws Exception {
        var session = FFmpegKit.execute(command);
        if (!ReturnCode.isSuccess(session.getReturnCode())) {
            String log = session.getAllLogsAsString();
            if (log.length() > 1400) log = log.substring(log.length() - 1400);
            throw new Exception("Xử lý video thất bại:\n" + log);
        }
    }
    private static String q(File f) { return "\"" + f.getAbsolutePath().replace("\"", "\\\"") + "\""; }
    private static String escapeFilter(File f) { return f.getAbsolutePath().replace("\\", "\\\\").replace(":", "\\:").replace("'", "\\'"); }
}
