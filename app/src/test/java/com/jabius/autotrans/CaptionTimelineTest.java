package com.jabius.autotrans;

import org.junit.Test;
import static org.junit.Assert.*;

public class CaptionTimelineTest {
    private final CaptionTimeline clock=new CaptionTimeline(true);

    @Test public void slowResultStartsItsOwnClock() {
        clock.preview("one");
        clock.advance(0,true);
        assertEquals("one",clock.pending());
        clock.finish(1,"one","하나");
        clock.advance(11000,true);
        assertEquals(17000,clock.next(true));
        clock.advance(16999,true);
        assertEquals("하나",clock.current().text);
        clock.advance(17000,true);
        assertNull(clock.current());
    }

    @Test public void nextPreviewCannotEraseOrMixWithPreviousTranslation() {
        clock.finish(1,"first","첫 문장");
        clock.advance(0,true);
        clock.preview("second");
        clock.advance(100,true);
        assertEquals("first",clock.current().source);
        assertEquals(2500,clock.next(true));
        assertEquals(6000,clock.next(false));
        clock.advance(2500,true);
        assertNull(clock.current());
        assertEquals("second",clock.pending());
    }

    @Test public void longLinesAndQueuedTranslationsAreTimedFromPresentation() {
        clock.finish(1,"first","가".repeat(90));
        clock.advance(0,true);
        assertEquals(10000,clock.next(true));
        clock.finish(2,"second","두 번째");
        clock.advance(6999,true);
        assertEquals(7000,clock.next(true));
        clock.advance(7111,true);
        assertEquals("두 번째",clock.current().text);
        assertEquals(13111,clock.next(true));
        clock.advance(10000,true);
        assertNotNull(clock.current());
    }

    @Test public void revisionsShareOneQueueSlot() {
        clock.finish(0,"initial","처음");
        clock.advance(0,false);
        clock.finish(1,"I","나");
        clock.finish(1,"I like","좋아해");
        clock.finish(1,"I like it","그게 좋아");
        clock.finish(2,"you","너");
        clock.advance(2500,false);
        assertEquals("그게 좋아",clock.current().text);
        clock.advance(5000,false);
        assertEquals("너",clock.current().text);
    }

    @Test public void repeatedResultDoesNotRestartReadingTime() {
        clock.finish(7,"first","첫 문장");
        clock.advance(0,true);
        clock.finish(7,"first","첫 문장");
        clock.advance(2600,true);
        assertEquals(6000,clock.next(true));
        clock.advance(6000,true);
        assertNull(clock.current());
    }

    @Test public void ocrMissRespectsReadingTime() {
        CaptionTimeline ocr=new CaptionTimeline(false);
        ocr.finish(1,"first","첫 문장");
        ocr.advance(100,true);
        assertEquals(0,ocr.next(true));
        ocr.clearWhenRead();
        ocr.advance(1600,true);
        assertNotNull(ocr.current());
        ocr.advance(2600,true);
        assertNull(ocr.current());
    }
}
