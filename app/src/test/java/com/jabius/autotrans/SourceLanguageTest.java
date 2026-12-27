package com.jabius.autotrans;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class SourceLanguageTest {
    @Test public void shortAmbiguousTextRetainsContext() {
        SourceLanguage source=new SourceLanguage();
        assertEquals("en",source.detect("<|en|>","Good afternoon"));
        assertEquals("en",source.detect("<|zh|>","42"));
        assertEquals("ja",source.detect("<|ja|>","今日は晴れ"));
        assertEquals("ja",source.detect(null,"明日"));
        assertEquals("zh",source.detect("<|zh|>","今天天气很好"));
        assertEquals("ko",source.detect("<|ko|>","안녕하세요"));
    }
}
