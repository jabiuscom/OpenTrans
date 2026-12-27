package com.jabius.autotrans;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.media.projection.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;

public class CaptionService extends Service {
    // Keep credentials out of Intent extras, saved state and persistent settings.
    private static ServerTranslator staged;
    private static long generation;
    static long stage(ServerTranslator server) {
        staged=server;
        long id=++generation;
        new Handler(Looper.getMainLooper()).postDelayed(()->{
            if (generation==id) staged=null;
        },30000);
        return id;
    }
    private volatile TranslationProvider provider;
    boolean economy;
    private DeviceTranslator backup;
    private int failures;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private MediaProjection projection;
    private final SourceLanguage detector=new SourceLanguage();
    private String target;
    private ScreenReader screen;
    private TextView subtitle;
    private static boolean running;
    static boolean isRunning() { return running; }
    static Runnable onStateChange;
    private static void setRunning(boolean active) {
        running=active;
        if (onStateChange!=null) onStateChange.run();
    }
    private final SharedPreferences.OnSharedPreferenceChangeListener styleListener=(prefs,key)->{
        if (subtitle!=null && active()) CaptionStyle.apply(subtitle);
    };
    private boolean voiceMode;
    private final Runnable hide=()->{if (active()) subtitle.setVisibility(View.GONE);};
    private volatile boolean closed;
    private String previous="",lastTranslation="";
    private long lastSeen;
    private final MediaProjection.Callback events = new MediaProjection.Callback() {
        @Override public void onStop() { stopSelf(); }
        @Override public void onCapturedContentResize(int width,int height) {
            if (screen!=null) screen.resize(width,height);
        }
    };

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent intent,int flags,int id) {
        if ("stop".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (projection!=null) return START_NOT_STICKY;
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("live",getString(R.string.live),NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,CaptionService.class)
                .setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,"live")
                .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(intent.getBooleanExtra("audio",false)?getString(R.string.audio_live):getString(R.string.ocr_live))
                .setContentText(getString(R.string.tap_stop)).setContentIntent(stop).setOngoing(true).build());
        try {
            economy=DevicePolicy.reduced(this);
            if (intent.hasExtra("session")) {
                if (intent.getBooleanExtra("backup",false)) backup=new DeviceTranslator(this);
                if (intent.getLongExtra("session",-1)!=generation || staged==null) {
                    fail(getString(R.string.restart));
                    return START_NOT_STICKY;
                }
                provider=staged;
                staged=null;
            } else provider=new DeviceTranslator(this);
            Intent grant=intent.getParcelableExtra("grant");
            projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,grant);
            projection.registerCallback(events,main);
            TextView view=new TextView(this);

            CaptionStyle.apply(view);
            view.setMaxLines(5);
            view.setEllipsize(android.text.TextUtils.TruncateAt.END);
            view.setText(intent.getBooleanExtra("audio",false)?getString(R.string.audio_start):getString(R.string.ocr_start));
            view.setOnLongClickListener(v->{stopSelf();return true;});
            WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
            p.gravity=(intent.getBooleanExtra("audio",false)?Gravity.BOTTOM:Gravity.TOP)|Gravity.CENTER_HORIZONTAL;
            p.y=(int)(getResources().getDisplayMetrics().density*62);
            if (intent.getBooleanExtra("audio",false)) {
                view.setOnTouchListener(new View.OnTouchListener() {
                    private float down;
                    private int initial;
                    private boolean moving;
                    @Override public boolean onTouch(View v,MotionEvent e) {
                        if (e.getActionMasked()==MotionEvent.ACTION_DOWN) {
                            down=e.getRawY();
                            initial=p.y;
                            moving=false;
                        } else if (e.getActionMasked()==MotionEvent.ACTION_MOVE) {
                            int dy=Math.round(down-e.getRawY());
                            WindowManager wm=getSystemService(WindowManager.class);
                            if (Math.abs(dy)>ViewConfiguration.get(v.getContext()).getScaledTouchSlop()) {
                                moving=true;
                                v.cancelLongPress();
                            }
                            if (moving) {
                                int max=wm.getCurrentWindowMetrics().getBounds().height()-v.getHeight();
                                p.y=Math.max(0,Math.min(max,initial+dy));
                                wm.updateViewLayout(v,p);
                            }
                        }
                        return false;
                    }
                });
            }
            getSystemService(WindowManager.class).addView(view,p);
            subtitle=view;
            CaptionStyle.preferences(this).registerOnSharedPreferenceChangeListener(styleListener);
            setRunning(true);

            voiceMode=intent.getBooleanExtra("audio",false);
            target=intent.getStringExtra("target");
            if (intent.getBooleanExtra("audio",false)) {
                worker.execute(()->{
                    try { new PlaybackReader().run(this,projection); }
                    catch (Exception | LinkageError e) { fail(getString(R.string.audio_error)); }
                });
            } else {
                screen=new ScreenReader(this,projection,"ja",worker);
                display(getString(R.string.waiting));
                screen.start();
            }
        } catch (RuntimeException e) { fail(getString(R.string.permission_error)); }
        return START_NOT_STICKY;
    }
    boolean active() { return !closed; }
    void fail(String message) {
        main.post(()->{
            if (closed) return;
            Toast.makeText(this,message,Toast.LENGTH_LONG).show();
            stopSelf();
        });
    }
    void display(String message) {
        main.post(()->{
            if (closed) return;
            subtitle.setText(message);
            subtitle.setVisibility(View.VISIBLE);
            main.removeCallbacks(hide);
            if (voiceMode) main.postDelayed(hide,3600);
        });
    }
    private void displayPair(String source,String result) {
        boolean dual=CaptionStyle.preferences(this).getBoolean("dual",false);
        display(dual && !source.equals(result)?source+"\n"+result:result);
    }
    // Called only on the serial worker. Keep a subtitle through brief OCR misses.
    void translate(String raw, boolean audio, String tag) throws Exception {
        String text=raw.replaceAll("\\s+"," ").trim();
        long now=SystemClock.elapsedRealtime();
        if (text.isEmpty()) {
            if (audio || now-lastSeen>1400) {
                previous="";
                display(audio ? getString(R.string.waiting_audio) : getString(R.string.waiting_text));
            }
            return;
        }
        lastSeen=now;
        if (previous.equals(text) && !previous.isEmpty()) {
            if (audio) displayPair(text,lastTranslation);
            return;
        }
        String source=detector.detect(tag,text);
        if (source.isEmpty() || source.equals(target)) {
            previous="";
            display(text);
            return;
        }
        if (closed) return;
        try {
            String result=provider.translate(source,target,text);
            if (result==null || closed) return;
            failures=0;
            previous=text;
            lastTranslation=result.isEmpty()?text:result;
            displayPair(text,lastTranslation);
        } catch (Exception problem) {
            if (closed) return;
            if (!(provider instanceof ServerTranslator)) throw problem;
            if (backup!=null) {
                provider.close();
                provider=backup;
                backup=null;
                main.post(()->{if (active()) Toast.makeText(this,R.string.switched,Toast.LENGTH_LONG).show();});
                translate(text,audio,tag);
                return;
            }
            if (++failures>=3) fail(getString(R.string.server_failed));
            else display(getString(R.string.server_error));
        }
    }
    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (screen!=null && Build.VERSION.SDK_INT<34) screen.fitDisplay();
    }
    @Override public void onDestroy() {
        closed=true;
        setRunning(false);
        CaptionStyle.preferences(this).unregisterOnSharedPreferenceChangeListener(styleListener);
        if (provider instanceof ServerTranslator) provider.close();
        main.removeCallbacks(hide);
        if (screen!=null) screen.close();
        if (projection!=null) {
            projection.unregisterCallback(events);
            projection.stop();
        }
        if (subtitle!=null) getSystemService(WindowManager.class).removeView(subtitle);
        worker.execute(()->{
            if (provider instanceof DeviceTranslator) provider.close();
            if (backup!=null) backup.close();
        });
        worker.shutdown();
        super.onDestroy();
    }
}
