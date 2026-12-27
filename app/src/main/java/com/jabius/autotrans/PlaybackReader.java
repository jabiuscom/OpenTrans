package com.jabius.autotrans;

import android.annotation.SuppressLint;
import android.media.*;
import java.util.concurrent.*;
import android.media.projection.MediaProjection;
import com.k2fsa.sherpa.onnx.*;
import static com.jabius.autotrans.SpeechChunk.*;

final class PlaybackReader {
    @SuppressLint("MissingPermission")
    void run(CaptionService service,MediaProjection projection) throws Exception {
        service.display(service.getString(R.string.asr));
        OfflineRecognizer recognizer=create(service.getAssets(),service.economy?2:3);
        try {
            if (!service.active()) return;
            AudioPlaybackCaptureConfiguration capture=new AudioPlaybackCaptureConfiguration.Builder(projection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build();
            AudioFormat format=new AudioFormat.Builder().setSampleRate(RATE)
                .setChannelMask(AudioFormat.CHANNEL_IN_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build();
            AudioRecord record=new AudioRecord.Builder().setAudioFormat(format)
                .setAudioPlaybackCaptureConfig(capture).setBufferSizeInBytes(RATE*2*3).build();
            try {
                record.startRecording();
                if (record.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)
                    throw new IllegalStateException();
                service.display(service.getString(R.string.ready));
                read(service,record,recognizer);
            } finally { record.release(); }
        } finally { recognizer.release(); }
    }

    private void read(CaptionService service,AudioRecord record,OfflineRecognizer recognizer)
            throws InterruptedException {
        // Keep capturing during inference. A slow device skips outdated previews.
        ThreadPoolExecutor decoder=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(1),new ThreadPoolExecutor.DiscardOldestPolicy());
        try {
            SpeechChunk chunk=new SpeechChunk(service.economy);
            short[] buffer=new short[BLOCK];
            while (service.active()) {
                int n=record.read(buffer,0,chunk.nextSize());
                if (n<=0) throw new IllegalStateException("AudioRecord read failed");
                long phrase=chunk.phraseId();
                float[] samples=chunk.append(buffer,n);
                if (samples==null) continue;
                decoder.execute(()->{
                    if (!service.active()) return;
                    try {
                        OfflineStream stream=recognizer.createStream();
                        try {
                            stream.acceptWaveform(samples,RATE);
                            recognizer.decode(stream);
                            OfflineRecognizerResult result=recognizer.getResult(stream);
                            String text=clean(result.getText());
                            if (!text.isEmpty() && service.active())
                                service.translate(text,true,result.getLang(),phrase);
                        } finally { stream.release(); }
                    } catch (Exception e) { service.fail(service.getString(R.string.speech_error)); }
                });
            }
        } finally {
            decoder.shutdown();
            while (!decoder.awaitTermination(1,TimeUnit.SECONDS)) {
                // The native recognizer must outlive the last decode.
            }
        }
    }

    static OfflineRecognizer create(android.content.res.AssetManager assets) {
        return create(assets,3);
    }

    private static OfflineRecognizer create(android.content.res.AssetManager assets,int threads) {
        OfflineRecognizerConfig config=new OfflineRecognizerConfig();
        OfflineModelConfig model=config.getModelConfig();
        model.setTokens("tokens.txt");
        model.setNumThreads(threads);
        model.getSenseVoice().setModel("model.int8.onnx");
        model.getSenseVoice().setLanguage("auto");
        model.getSenseVoice().setUseInverseTextNormalization(true);
        return new OfflineRecognizer(assets,config);
    }
}
