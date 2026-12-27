package com.jabius.autotrans;

import java.util.ArrayDeque;

/** Main-thread presentation clock. Only time spent on screen counts as reading time. */
final class CaptionTimeline {
    static final class Line {
        final long phrase;
        final String source, text;
        Line(long phrase,String source,String text) {
            this.phrase=phrase;
            this.source=source;
            this.text=text;
        }
    }

    private final ArrayDeque<Line> ready=new ArrayDeque<>();
    private Line current;
    private String pending;
    private long releaseAt, clearAt;
    private final boolean audio;
    private boolean clearRequested;

    CaptionTimeline(boolean audio) { this.audio=audio; }

    void preview(String text) {
        pending=text;
        clearRequested=false;
    }

    void finish(long id,String source,String text) {
        pending=null;
        clearRequested=false;
        Line last=ready.peekLast();
        Line latest=last!=null?last:current;
        if (latest!=null && (!audio || latest.phrase==id)
                && latest.source.equals(source) && latest.text.equals(text)) return;
        // Revisions of an accumulating speech window share one position in the queue.
        if (last!=null && last.phrase==id) ready.removeLast();
        if (ready.size()==2) ready.removeFirst();
        ready.addLast(new Line(id,source,text));
    }

    void clearWhenRead() {
        pending=null;
        clearRequested=true;
    }

    void advance(long now,boolean dual) {
        if (current!=null && now<releaseAt) return;
        if (!ready.isEmpty()) {
            current=ready.removeFirst();
            int n=current.text.codePointCount(0,current.text.length());
            long hold=Math.min(7000,Math.max(2500,1000L+90L*n));
            releaseAt=now+hold;
            clearAt=now+Math.max(6000,hold+3000);
        } else if (clearRequested || (dual && pending!=null) || (audio && now>=clearAt)) {
            current=null;
        }
    }

    long next(boolean dual) {
        if (current==null) return 0;
        if (!ready.isEmpty() || clearRequested || (dual && pending!=null)) return releaseAt;
        return audio?clearAt:0;
    }
    Line current() { return current; }
    String pending() { return pending; }
}
