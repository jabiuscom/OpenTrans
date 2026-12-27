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
        for (int end:new int[]{25,36}) {
            float[] result=feed(8192,end==25?13:11);
            assertEquals(end*1600,result.length);
            assertEquals(-0.5f,result[0],0);
        }
        assertEquals(1,chunk.phraseId());
        assertEquals(19200,feed(8192,12).length);
    }
    @Test public void relativePauseClosesSpeechBeforeHardLimit() {
        assertNotNull(feed(8000,12));
        assertNull(feed(6000,5));
        assertNull(feed(420,1));
        assertEquals(19*SpeechChunk.BLOCK,feed(390,1).length);
        assertEquals(1,chunk.phraseId());
        assertNotNull(feed(200,12));
        assertNull(feed(200,7));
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
    @Test public void economySkipsPreviewsAndStillEndsAtPauses() {
        SpeechChunk limited=new SpeechChunk(true);
        short[] input=new short[SpeechChunk.BLOCK];
        Arrays.fill(input,(short)1234);
        for(int i=0;i<35;i++) assertNull(limited.append(input,input.length));
        assertEquals(36*input.length,limited.append(input,input.length).length);
        for(int i=0;i<8;i++) assertNull(limited.append(input,input.length));
        Arrays.fill(input,(short)0);
        assertNull(limited.append(input,input.length));
        assertNull(limited.append(input,input.length));
        assertEquals(11*input.length,limited.append(input,input.length).length);
    }
    @Test public void conservativeDeviceDefaults() {
        long gb=1024L*1024*1024;
        assertTrue(DevicePolicy.recommend(true,8*gb,8));
        assertTrue(DevicePolicy.recommend(false,3*gb,8));
        assertTrue(DevicePolicy.recommend(false,8*gb,2));
        assertFalse(DevicePolicy.recommend(false,8*gb,8));
    }
    @Test public void stripMarkers() {
        assertEquals("こんにちは",SpeechChunk.clean("<|ja|><|NEUTRAL|> こんにちは "));
        assertEquals("ない場合は50円。",SpeechChunk.clean("ない 場 合は50円 。"));
        assertEquals("",SpeechChunk.clean("<|en|> ."));
        assertEquals("one two",SpeechChunk.clean("one two"));
    }

    @Test public void continuousSpeechNeedsOneTranslationPerWindow() {
        int previews=0,finals=0;
        short[] input=new short[SpeechChunk.BLOCK];
        Arrays.fill(input,(short)1400);
        for(int i=0;i<18000;i++) {
            long before=chunk.phraseId();
            if (chunk.append(input,input.length)==null) continue;
            if (before==chunk.phraseId()) previews++;
            else finals++;
        }
        assertEquals(1000,previews);
        assertEquals(500,finals);
    }
}
