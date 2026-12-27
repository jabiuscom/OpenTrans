package com.jabius.autotrans;

import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.MediaProjection;
import android.os.*;
import android.view.WindowManager;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.nio.ByteBuffer;
import java.util.concurrent.*;

final class ScreenReader {
    private final CaptionService service;
    private final MediaProjection projection;
    private final ExecutorService worker;
    private final TextRecognizer ocr;
    private final Handler main=new Handler(Looper.getMainLooper());
    private ByteBuffer crop;
    private ImageReader reader;
    private VirtualDisplay display;
    private int width,height;
    private boolean started;

    ScreenReader(CaptionService s,MediaProjection p,String lang,ExecutorService executor) {
        service=s;
        projection=p;
        worker=executor;
        if ("ja".equals(lang)) ocr=TextRecognition.getClient(new JapaneseTextRecognizerOptions.Builder().build());
        else if ("zh".equals(lang)) ocr=TextRecognition.getClient(new ChineseTextRecognizerOptions.Builder().build());
        else ocr=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    }
    void start() {
        started=true;
        fitDisplay();
        main.post(this::poll);
    }
    void fitDisplay() {
        Rect r=service.getSystemService(WindowManager.class).getMaximumWindowMetrics().getBounds();
        resize(r.width(),r.height());
    }
    void resize(int w,int h) {
        if (!started || w<=0 || h<=0) return;
        float scale=Math.min(1f,1920f/Math.max(w,h));
        int x=Math.round(w*scale), y=Math.round(h*scale);
        if (x==width && y==height) return;
        width=x;
        height=y;
        int dpi=service.getResources().getDisplayMetrics().densityDpi;
        try {
            if (display!=null) display.setSurface(null);
            if (reader!=null) reader.close();
            reader=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,3);
            if (display==null) {
                display=projection.createVirtualDisplay("OpenTrans",width,height,dpi,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,main);
                if (display==null) throw new IllegalStateException();
            } else {
                display.resize(width,height,dpi);
                display.setSurface(reader.getSurface());
            }
        } catch (RuntimeException e) { started=false; service.fail(service.getString(R.string.capture_error)); }
    }
    private void poll() {
        if (!started) return;
        try (Image frame=reader.acquireLatestImage()) {
            if (frame==null) {
                main.postDelayed(this::poll,150);
                return;
            }
            Image.Plane plane=frame.getPlanes()[0];
            int top=height*55/100;
            ByteBuffer pixels=plane.getBuffer();
            int bytes=width*(height-top)*4;
            if (crop==null || crop.capacity()!=bytes) crop=ByteBuffer.allocateDirect(bytes);
            crop.clear();
            for (int row=top;row<height;row++) {
                int offset=row*plane.getRowStride();
                pixels.limit(offset+width*4).position(offset);
                crop.put(pixels);
            }
            Bitmap image=Bitmap.createBitmap(width,height-top,Bitmap.Config.ARGB_8888);
            image.copyPixelsFromBuffer(crop.flip());
            worker.execute(()->recognize(image));
        } catch (RuntimeException e) { service.fail(service.getString(R.string.read_error)); }
    }
    private void recognize(Bitmap image) {
        try {
            Text result=Tasks.await(ocr.process(InputImage.fromBitmap(image,0)));
            service.translate(result.getText(),false,null,android.os.SystemClock.elapsedRealtime());
            if (service.active()) main.postDelayed(this::poll,400);
        } catch (Exception e) { service.fail(service.getString(R.string.ocr_error)); }
        finally { image.recycle(); }
    }
    void close() {
        started=false;
        main.removeCallbacksAndMessages(null);
        if (display!=null) display.release();
        if (reader!=null) reader.close();
        worker.execute(ocr::close);
    }
}
