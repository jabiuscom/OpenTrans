package com.jabius.autotrans;

import java.util.Arrays;

// Re-decode the same phrase as it grows. Silence ends a phrase, never starts one.
final class SpeechChunk {
    static final int RATE=16000, BLOCK=RATE/10;
    private final float[] samples=new float[36*BLOCK];
    private final boolean economy;
    private int size,quiet,spoken,next=12*BLOCK;
    // A short dip between words is useful once there is enough context.
    // Keep the absolute gate for starting speech so quiet speakers are still heard.
    private long peakPower;
    private int softPause;
    private long phrase;
    long phraseId() { return phrase; }

    SpeechChunk() { this(false); }
    SpeechChunk(boolean economy) { this.economy=economy; }

    float[] append(short[] input,int count) {
        long energy=0;
        for (int i=0;i<count;i++) energy+=input[i]*input[i];
        if (count==0) return null;
        long power=energy/count;
        boolean voice=power>64L*64;
        if (!voice && size==0) return null;
        peakPower=Math.max(peakPower,power);
        long pausePower=Math.max(64L*64,Math.min(640L*640,peakPower/100));
        softPause=power<=pausePower?softPause+count:0;
        if (voice) {
            quiet=0;
            spoken+=count;
        } else quiet+=count;
        for(int i=0;i<count;i++) samples[size++]=input[i]/32768f;

        boolean end=size==samples.length || quiet>=3*BLOCK || (size>=18*BLOCK && softPause>=2*BLOCK);
        if (!end && (economy || size<next)) return null;
        float[] result=spoken>=2*BLOCK ? Arrays.copyOf(samples,size) : null;
        if (end) {
            phrase++;
            size=quiet=spoken=softPause=0;
            peakPower=0;
            next=12*BLOCK;
        } else next=size+13*BLOCK;
        return result;
    }
    int nextSize() { return Math.min(BLOCK,samples.length-size); }
    static String clean(String raw) {
        String text=raw.replaceAll("<\\|[^|]*\\|>","").trim();
        if (!text.matches("(?s).*[\\p{L}\\p{N}].*")) return "";
        return text.replaceAll("(?<=[一-鿿ぁ-ヿ]) +(?=[一-鿿ぁ-ヿ])","")
                .replaceAll(" +([、。！？])","$1");
    }
}
