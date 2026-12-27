package com.jabius.autotrans;

import java.util.Arrays;

// Re-decode the same phrase as it grows. Silence ends a phrase, never starts one.
final class SpeechChunk {
    static final int RATE=16000, BLOCK=RATE/10;
    private final float[] samples=new float[64*BLOCK];
    private final boolean economy;
    private int size,quiet,spoken,next=12*BLOCK;
    private long phrase;
    long phraseId() { return phrase; }

    SpeechChunk() { this(false); }
    SpeechChunk(boolean economy) { this.economy=economy; }

    float[] append(short[] input,int count) {
        long energy=0;
        for (int i=0;i<count;i++) energy+=input[i]*input[i];
        boolean voice=energy>64L*64*count;
        if (!voice && size==0) return null;
        if (voice) {
            quiet=0;
            spoken+=count;
        } else quiet+=count;
        for(int i=0;i<count;i++) samples[size++]=input[i]/32768f;

        boolean end=size==samples.length || (economy && size>=36*BLOCK) || quiet>=3*BLOCK || (size>=40*BLOCK && quiet>=2*BLOCK);
        if (!end && (economy || size<next)) return null;
        float[] result=spoken>=2*BLOCK ? Arrays.copyOf(samples,size) : null;
        if (end) {
            phrase++;
            size=quiet=spoken=0;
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
