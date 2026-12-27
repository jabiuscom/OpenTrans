package com.jabius.autotrans;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.nl.translate.*;
import java.util.concurrent.*;

final class DeviceTranslator implements TranslationProvider {
    private final CaptionService service;
    private final java.util.Map<String,Translator> translators=new java.util.HashMap<>();
    private final java.util.Map<String,com.google.android.gms.tasks.Task<Void>> downloads=new java.util.HashMap<>();
    private JapaneseTranslator japanese;
    private boolean japaneseFailed;
    DeviceTranslator(CaptionService service) {
        this.service=service;
        try { japaneseFailed=service.economy || !CaptionStyle.preferences(service).getBoolean("direct_ja",true)
                || service.getAssets().list("jako").length==0; }
        catch (java.io.IOException e) { japaneseFailed=true; }
    }

    @Override public String translate(String source,String target,String text) throws Exception {
        if ("ja".equals(source) && "ko".equals(target) && !japaneseFailed) {
            try {
                if (japanese==null) {
                    service.display(service.getString(R.string.japanese));
                    japanese=JapaneseModel.open(service);
                }
                if (!service.active()) return null;
                String direct=japanese.translate(text);
                if (!direct.isEmpty()) {
                    return direct;
                }
            } catch (Exception | LinkageError problem) {
                japaneseFailed=true;
                android.util.Log.w("ATVoice","Direct translation unavailable: "+problem.getClass().getSimpleName());
                service.display(service.getString(R.string.fallback));
            }
        }
        Translator translator=translators.get(source);
        if (translator==null) {
            translator=Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(source).setTargetLanguage(target).build());
            translators.put(source,translator);
            downloads.put(source,translator.downloadModelIfNeeded());
        }
        com.google.android.gms.tasks.Task<Void> ready=downloads.get(source);
        if (!ready.isComplete()) {
            service.display(service.getString(R.string.loading)+" "+source+" → "+target);
            try { Tasks.await(ready,350,TimeUnit.MILLISECONDS); }
            catch (TimeoutException e) { return null; }
            catch (ExecutionException e) { service.fail(service.getString(R.string.download_failed)); return null; }
        }
        if (!ready.isSuccessful()) {
            service.fail(service.getString(R.string.download_failed));
            return null;
        }
        return Tasks.await(translator.translate(text),10,TimeUnit.SECONDS);
    }

    @Override public void close() {
        if (japanese!=null) {
            try { japanese.close(); } catch (ai.onnxruntime.OrtException ignored) {}
        }
        for (Translator t:translators.values()) t.close();
    }
}
