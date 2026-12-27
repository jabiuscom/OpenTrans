package com.jabius.autotrans;

/** Receives recognized text only. One instance per capture session. */
interface TranslationProvider extends AutoCloseable {
    String translate(String source, String target, String text) throws Exception;
    @Override void close();
}
