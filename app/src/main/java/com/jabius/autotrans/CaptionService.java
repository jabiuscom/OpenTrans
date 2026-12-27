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
    private TextView subtitle,original,upcoming;
    private LinearLayout overlay;
    private CaptionTimeline timeline;
    private String status;
    private final Runnable tick=this::render;
    private static boolean running;
    static boolean isRunning() { return running; }
    static Runnable onStateChange;
    private static void setRunning(boolean active) {
        running=active;
        if (onStateChange!=null) onStateChange.run();
    }
    private final SharedPreferences.OnSharedPreferenceChangeListener styleListener=(prefs,key)->{
        if (subtitle!=null && active()) { applyStyle(); render(); }
    };
    private boolean voiceMode;

    private volatile boolean closed;
    private String previous="",lastTranslation="";
    private long lastSeen,previousAt;
    private String previousSource="";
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
            voiceMode=intent.getBooleanExtra("audio",false);
            timeline=new CaptionTimeline(voiceMode);
            LinearLayout view=overlay=new LinearLayout(this);
            view.setOrientation(LinearLayout.VERTICAL);
            view.setGravity(Gravity.CENTER);
            original=new TextView(this);
            original.setMaxLines(2);
            original.setEllipsize(android.text.TextUtils.TruncateAt.END);
            original.setVisibility(View.GONE);
            subtitle=new TextView(this);
            view.addView(original);
            view.addView(subtitle);
            upcoming=new TextView(this);
            upcoming.setMaxLines(1);
            upcoming.setEllipsize(android.text.TextUtils.TruncateAt.END);
            upcoming.setGravity(Gravity.CENTER);
            upcoming.setTextColor(0xff8aefdc);
            upcoming.setVisibility(View.GONE);
            view.addView(upcoming);
            applyStyle();
            status=getString(voiceMode?R.string.audio_start:R.string.ocr_start);
            subtitle.setText(status);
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
            CaptionStyle.preferences(this).registerOnSharedPreferenceChangeListener(styleListener);
            setRunning(true);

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
    private void applyStyle() {
        CaptionStyle.apply(subtitle);
        CaptionStyle.apply(original);
        overlay.setBackground(subtitle.getBackground());
        overlay.setPadding(subtitle.getPaddingLeft(),subtitle.getPaddingTop(),
                subtitle.getPaddingRight(),subtitle.getPaddingBottom());
        subtitle.setBackground(null);
        original.setBackground(null);
        subtitle.setPadding(0,0,0,0);
        original.setPadding(0,0,0,Math.round(getResources().getDisplayMetrics().density*3));
        original.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,subtitle.getTextSize()*.80f);
        original.setTextColor(0xffeeeeee);
        upcoming.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,subtitle.getTextSize()*.78f);
    }

    private void render() {
        if (closed) return;
        main.removeCallbacks(tick);
        long now=SystemClock.uptimeMillis();
        boolean dual=CaptionStyle.preferences(this).getBoolean("dual",true);
        timeline.extraSeconds(CaptionStyle.preferences(this).getInt("extra_hold",0));
        timeline.advance(now,dual);
        CaptionTimeline.Line line=timeline.current();
        String source=null;
        String text=status;
        if (line!=null) {
            text=line.text;
            if (dual && !text.equals(line.source)) source=line.source;
        } else if (dual && timeline.pending()!=null) {
            text=timeline.pending();
        }
        boolean more=dual && voiceMode && line!=null && timeline.pending()!=null;
        upcoming.setText(more?"› "+timeline.pending():null);
        upcoming.setVisibility(more?View.VISIBLE:View.GONE);
        original.setText(source);
        original.setVisibility(source==null?View.GONE:View.VISIBLE);
        subtitle.setText(text);
        overlay.setVisibility(text==null?View.GONE:View.VISIBLE);
        long next=timeline.next(dual);
        if (next!=0) main.postAtTime(tick,next);
    }

    private final Runnable clearStatus=()->{ status=null; render(); };
    void display(String message) {
        main.post(()->{
            if (closed) return;
            status=message;
            main.removeCallbacks(clearStatus);
            if (voiceMode) main.postDelayed(clearStatus,3600);
            render();
        });
    }

    void preview(long id,String text,boolean complete) {
        if (!complete && text.isEmpty()) return;
        main.post(()->{
            if (closed) return;
            timeline.preview(id,text.isEmpty()?null:text);
            render();
        });
    }

    private void displayPair(long phrase,String source,String result) {
        main.post(()->{
            if (closed) return;
            status=null;
            timeline.finish(phrase,source,result);
            render();
        });
    }
    // Called only on the serial worker. Keep a subtitle through brief OCR misses.
    void translate(String raw, boolean audio, String tag,long phrase) throws Exception {
        String text=raw.replaceAll("\\s+"," ").trim();
        long now=SystemClock.elapsedRealtime();
        if (text.isEmpty()) {
            if (audio || now-lastSeen>1400) {
                previous="";
                main.post(()->{ if (active()) timeline.clearWhenRead(); });
                display(audio ? getString(R.string.waiting_audio) : getString(R.string.waiting_text));
            }
            return;
        }
        lastSeen=now;
        String source=detector.detect(tag,text);
        if (previous.equals(text) && !previous.isEmpty() && (!audio || now-previousAt<12000 && previousSource.equals(source))) {
            if (audio) displayPair(phrase,text,lastTranslation);
            return;
        }
        if (source.isEmpty() || source.equals(target)) {
            previous="";
            displayPair(phrase,text,text);
            return;
        }
        if (closed) return;
        try {
            if (!audio) main.post(()->{
                if (closed) return;
                timeline.preview(phrase,text);
                render();
            });
            String result=audio && provider instanceof ServerTranslator
                    ?((ServerTranslator)provider).dialogue(source,target,text,now)
                    :provider.translate(source,target,text);
            if (closed) return;
            if (result==null) {
                displayPair(phrase,text,text);
                return;
            }
            failures=0;
            previous=text;
            previousAt=now;
            previousSource=source;
            lastTranslation=result.isEmpty()?text:result;
            displayPair(phrase,text,lastTranslation);
        } catch (Exception problem) {
            if (closed) return;
            if (!(provider instanceof ServerTranslator)) throw problem;
            if (backup!=null) {
                provider.close();
                provider=backup;
                backup=null;
                main.post(()->{if (active()) Toast.makeText(this,R.string.switched,Toast.LENGTH_LONG).show();});
                translate(text,audio,tag,phrase);
                return;
            }
            if (++failures>=3) fail(getString(R.string.server_failed));
            else {
                displayPair(phrase,text,text);
                main.post(()->{ if (active()) Toast.makeText(this,R.string.server_error,Toast.LENGTH_SHORT).show(); });
            }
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
        main.removeCallbacks(tick);
        main.removeCallbacks(clearStatus);
        if (screen!=null) screen.close();
        if (projection!=null) {
            projection.unregisterCallback(events);
            projection.stop();
        }
        if (overlay!=null) getSystemService(WindowManager.class).removeView(overlay);
        worker.execute(()->{
            if (provider instanceof DeviceTranslator) provider.close();
            if (backup!=null) backup.close();
        });
        worker.shutdown();
        super.onDestroy();
    }
}
