package com.jabius.autotrans;

import ai.onnxruntime.*;
import com.atilika.kuromoji.ipadic.Tokenizer;
import com.atilika.kuromoji.ipadic.Token;
import java.io.*;
import java.nio.*;
import java.nio.file.Files;
import java.text.Normalizer;
import java.util.*;

// Japanese BERT word pieces -> cached KoGPT2 decoder. Confined to the decoding thread.
final class JapaneseTranslator implements AutoCloseable {
    private final OrtEnvironment env=OrtEnvironment.getEnvironment();
    private final Map<String,Integer> vocab=new HashMap<>();
    private final List<String> korean;
    private final Tokenizer tokenizer=new Tokenizer();
    private final OrtSession encoder,decoder;
    JapaneseTranslator(File folder) throws IOException,OrtException {
        for(String line:Files.readAllLines(new File(folder,"vocab.txt").toPath()))
            vocab.put(line,vocab.size());
        korean=Files.readAllLines(new File(folder,"ko.txt").toPath());
        try(OrtSession.SessionOptions options=new OrtSession.SessionOptions()) {
            options.setIntraOpNumThreads(4);
            options.addConfigEntry("session.intra_op.allow_spinning","0");
            encoder=env.createSession(new File(folder,"encoder_model-int8.onnx").getPath(),options);
            try {
                decoder=env.createSession(new File(folder,"past-int8.onnx").getPath(),options);
            } catch (OrtException e) { encoder.close(); throw e; }
        }
    }
    private long[] encode(String input) {
        long[] ids=new long[128];
        ids[0]=2;
        int n=1;
        for(Token token:tokenizer.tokenize(Normalizer.normalize(input,Normalizer.Form.NFKC))) {
            String word=token.getSurface().trim();
            int start=n;
            for(int i=0;i<word.length();) {
                if (n==ids.length-1) return null;
                int j=word.length();
                Integer id=null;
                while (j>i && (id=vocab.get((i==0?"":"##")+word.substring(i,j)))==null) j--;
                if (id==null) { n=start; ids[n++]=1; break; }
                ids[n++]=id;
                i=j;
            }
        }
        ids[n++]=3;
        return Arrays.copyOf(ids,n);
    }
    String translate(String input) throws OrtException {
        long[] ids=encode(input);
        if (ids==null || ids.length<=2) return "";
        long[] mask=new long[ids.length];
        Arrays.fill(mask,1);
        try(OnnxTensor tokens=OnnxTensor.createTensor(env,new long[][]{ids});
            OnnxTensor attention=OnnxTensor.createTensor(env,new long[][]{mask});
            OrtSession.Result encoded=encoder.run(Map.of("input_ids",tokens,"attention_mask",attention));
            OnnxTensor empty=OnnxTensor.createTensor(env,FloatBuffer.allocate(0),new long[]{1,12,0,64})) {
            Map<String,OnnxTensor> feed=new HashMap<>();
            feed.put("encoder_hidden_states",(OnnxTensor)encoded.get(0));
            OrtSession.Result past=null;
            int id=1;
            StringBuilder sentence=new StringBuilder();
            try {
                for(int i=0;i<Math.min(56,ids.length*2+6);i++) {
                    for(int layer=0;layer<12;layer++) {
                        String key="past_key_values."+layer;
                        feed.put(key+".key",past==null?empty:(OnnxTensor)past.get(1+2*layer));
                        feed.put(key+".value",past==null?empty:(OnnxTensor)past.get(2+2*layer));
                    }
                    try(OnnxTensor current=OnnxTensor.createTensor(env,new long[][]{{id}})) {
                        feed.put("input_ids",current);
                        OrtSession.Result step=decoder.run(feed);
                        if (past!=null) past.close();
                        past=step;
                    }
                    FloatBuffer logits=((OnnxTensor)past.get(0)).getFloatBuffer();
                    float best=Float.NEGATIVE_INFINITY;
                    id=1;
                    for (int j=0;j<logits.limit();j++) {
                        float score=logits.get(j);
                        if (score>best) { best=score; id=j; }
                    }
                    if (id==1) return sentence.toString().replace('▁',' ').trim();
                    if (id<7 || id>=korean.size()) return "";
                    sentence.append(korean.get(id));
                }
                return "";
            } finally { if (past!=null) past.close(); }
        }
    }
    @Override public void close() throws OrtException {
        try { decoder.close(); } finally { encoder.close(); }
    }
}
