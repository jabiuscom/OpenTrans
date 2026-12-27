package com.jabius.autotrans;

import android.content.Context;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

// ONNX Runtime 1.17 reads paths. Stage the bundled files atomically once per build.
final class JapaneseModel {
    static synchronized JapaneseTranslator open(Context context) throws Exception {
        File dir=new File(context.getNoBackupFilesDir(),"jako-v1");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("model directory");
        for(String name:new String[]{"encoder_model-int8.onnx","past-int8.onnx","vocab.txt","ko.txt"}) {
            File dest=new File(dir,name);
            if (dest.isFile()) continue;
            File tmp=new File(dir,name+".tmp");
            try(InputStream input=context.getAssets().open("jako/"+name)) {
                Files.copy(input,tmp.toPath(),StandardCopyOption.REPLACE_EXISTING);
                Files.move(tmp.toPath(),dest.toPath(),StandardCopyOption.ATOMIC_MOVE);
            } finally { tmp.delete(); }
        }
        return new JapaneseTranslator(dir);
    }
}
