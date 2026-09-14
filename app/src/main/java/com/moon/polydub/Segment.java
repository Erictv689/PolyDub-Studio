package com.moon.polydub;

public final class Segment {
    public double start;
    public double end;
    public String source;
    public String translated;
    public String voice;

    public Segment(double start, double end, String source) {
        this.start = start;
        this.end = end;
        this.source = source;
        this.translated = source;
        this.voice = "coral";
    }
}
