package com.jabius.autotrans;

import androidx.test.platform.app.InstrumentationRegistry;
import android.app.Instrumentation;
import android.os.SystemClock;
import com.k2fsa.sherpa.onnx.*;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.nl.translate.*;
import java.io.*;
import java.nio.*;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import static org.junit.Assert.*;

public class VoiceTest {
    private boolean hasJapanese() throws IOException {
        return InstrumentationRegistry.getInstrumentation().getTargetContext()
                .getAssets().list("jako").length>0;
    }

    @Test public void directJapanese() throws Exception {
        org.junit.Assume.assumeTrue(hasJapanese());
        long start=SystemClock.elapsedRealtime();
        try (JapaneseTranslator direct=JapaneseModel.open(InstrumentationRegistry.getInstrumentation().getTargetContext())) {
            android.util.Log.i("ATDirect","load ms "+(SystemClock.elapsedRealtime()-start));
            String[][] cases={
                {"昨日、友達と一緒に映画を見に行こうと思ったんだけど、雨が降って行けなかった。","비","못"},
                {"この動画を最後まで見てくれてありがとうございます。","영상","감사"},
                {"うちの中学は弁当制で持っていけない場合は五十円の学校販売のパンを買う。","빵","도시락"},
                {"今日はいい天気ですね。","날씨","좋"},
                {"みんなが思ってるほど簡単な話じゃないんですよ。","간단","아니"}
            };
            for (String[] example:cases) {
                long t=SystemClock.elapsedRealtime();
                String result=direct.translate(example[0]);
                android.util.Log.i("ATDirect",result+" "+(SystemClock.elapsedRealtime()-t)+"ms");
                assertTrue(result,result.contains(example[1]) && result.contains(example[2]));
            }
        }
    }

    @Test public void sampleToKorean() throws Exception {
        Instrumentation i=InstrumentationRegistry.getInstrumentation();
        OfflineRecognizer model=PlaybackReader.create(i.getTargetContext().getAssets());
        try {
            for (String lang:new String[]{"ja","en","zh","ko"}) testLanguage(i,model,lang);
        } finally { model.release(); }
    }

    private void testLanguage(Instrumentation i, OfflineRecognizer model,String lang) throws Exception {
        ByteArrayOutputStream raw=new ByteArrayOutputStream();
        try(InputStream input=i.getContext().getAssets().open(lang+".pcm")) {
            byte[] part=new byte[4096];
            int n;
            while ((n=input.read(part))!=-1) raw.write(part,0,n);
        }
        ShortBuffer pcm=ByteBuffer.wrap(raw.toByteArray()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        SpeechChunk chunk=new SpeechChunk();
        SourceLanguage detector=new SourceLanguage();
        boolean matched=false;
        boolean amountTogether=false,closingTimeTogether=false;
        boolean translate=lang.equals("en") || lang.equals("ja");
        try(JapaneseTranslator direct=lang.equals("ja") && hasJapanese()?JapaneseModel.open(i.getTargetContext()):null;
            Translator translator=Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(translate?lang:"en").setTargetLanguage("ko").build())) {
            if (translate && direct==null) Tasks.await(translator.downloadModelIfNeeded(),60,TimeUnit.SECONDS);
            // Supply trailing silence so the last utterance is committed like live playback.
            ShortBuffer complete=ShortBuffer.allocate(pcm.remaining()+3*SpeechChunk.BLOCK);
            complete.put(pcm);
            complete.rewind();
            pcm=complete;
            while (pcm.hasRemaining()) {
                short[] block=new short[Math.min(chunk.nextSize(),pcm.remaining())];
                pcm.get(block);
                long id=chunk.phraseId();
                float[] audio=chunk.append(block,block.length);
                if (audio==null || id==chunk.phraseId()) continue;
                long started=SystemClock.elapsedRealtime();
                OfflineStream stream=model.createStream();
                try {
                    stream.acceptWaveform(audio,16000);
                    model.decode(stream);
                    String source=SpeechChunk.clean(model.getResult(stream).getText());
                    if (source.isEmpty()) continue;
                    if (source.contains("五十円") || source.contains("50円")) amountTogether=true;
                    if (source.contains("下午5点") || source.contains("下午五点")) closingTimeTogether=true;
                    String detected=detector.detect(model.getResult(stream).getLang(),source);
                    if (!lang.equals(detected)) continue;
                    String result=direct!=null?direct.translate(source):translate?Tasks.await(translator.translate(source),10,TimeUnit.SECONDS):source;
                    android.util.Log.i("ATBench",lang+" "+pcm.position()/16+"ms + "+
                        (SystemClock.elapsedRealtime()-started)+"ms "+source+" => "+result);
                    if (!translate || result.matches(".*[가-힣].*")) matched=true;
                } finally { stream.release(); }
            }
        }
        assertTrue(lang,matched);
        if (lang.equals("ja")) assertTrue("Keep 50 and yen in the same segment",amountTogether);
        if (lang.equals("zh")) assertTrue("Keep 5 PM together",closingTimeTogether);
    }
}
