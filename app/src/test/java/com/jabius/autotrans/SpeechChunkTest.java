package com.jabius.autotrans;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Arrays;

public class SpeechChunkTest {
    private final SpeechChunk chunk=new SpeechChunk();
    private float[] feed(int sample,int blocks) {
        short[] input=new short[SpeechChunk.BLOCK];
        Arrays.fill(input,(short)sample);
        float[] result=null;
        for(int i=0;i<blocks;i++) {
            assertNull(result);
            result=chunk.append(input,chunk.nextSize());
        }
        return result;
    }
    @Test public void continuousSpeech() {
        assertEquals(19200,feed(-16384,12).length);
        for (int end:new int[]{25,38,51,64}) {
            float[] result=feed(8192,13);
            assertEquals(end*1600,result.length);
            assertEquals(-0.5f,result[0],0);
        }
        assertEquals(19200,feed(8192,12).length);
    }
    @Test public void silence() { assertNull(feed(0,100)); }
    @Test public void pauseAndReset() {
        assertNull(feed(32000,9));
        assertEquals(19200,feed(0,3).length);
        assertNull(feed(0,30));
        assertEquals(19200,feed(9000,12).length);
    }
    @Test public void shortPausePreservesContext() {
        assertNull(feed(2000,10));
        assertEquals(19200,feed(0,2).length);
        assertEquals(40000,feed(2000,13).length);
    }
    @Test public void stripMarkers() {
        assertEquals("こんにちは",SpeechChunk.clean("<|ja|><|NEUTRAL|> こんにちは "));
        assertEquals("ない場合は50円。",SpeechChunk.clean("ない 場 合は50円 。"));
        assertEquals("",SpeechChunk.clean("<|en|> ."));
        assertEquals("one two",SpeechChunk.clean("one two"));
    }
}
