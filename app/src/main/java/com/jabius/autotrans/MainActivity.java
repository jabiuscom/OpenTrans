package com.jabius.autotrans;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import com.google.android.material.button.MaterialButton;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String[] LANGS={"ko","en","ja","zh","es","fr","de","it","pt","ru","hi","id","th","vi"};
    private static final String[] URLS={"","http://127.0.0.1:8080/v1/chat/completions",
            "http://127.0.0.1:11434/api/chat","http://127.0.0.1:5000/translate"};
    private static final int MINT=0xff73e8cd, FG=0xfff3f5fc, MUTED=0xffa6afc2, SURFACE=0xff1b202d;
    private static final int MATCH=-1, WRAP=-2;
    private SharedPreferences prefs;
    private LinearLayout server;
    private EditText address,model,key;
    private TextView privacy,languageValue,engineValue,styleValue,sample,status;
    private MaterialButton start,audioButton,screenButton;
    private boolean voice=true;
    private int current=-1,language;
    private ServerTranslator pending;
    private String[] languages,engines,examples;

    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private android.graphics.drawable.GradientDrawable box(int color,int radius) {
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }
    private LinearLayout stack(boolean horizontal) {
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if (horizontal) layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }
    private void add(LinearLayout parent,View child,int top) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH,WRAP);
        lp.topMargin=dp(top);
        parent.addView(child,lp);
    }
    private TextView text(String value,int size,int color,boolean strong) {
        TextView t=new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (strong) t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setLineSpacing(dp(2),1);
        return t;
    }
    private ImageView icon(int resource,int color,int size) {
        ImageView v=new ImageView(this);
        v.setImageResource(resource);
        if (color!=0) v.setColorFilter(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));
        return v;
    }
    private void clickable(View view,View.OnClickListener action) {
        view.setForeground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x27ffffff),null,box(Color.WHITE,14)));
        view.setOnClickListener(action);
    }
    private MaterialButton button(int title,int symbol,View.OnClickListener action) {
        MaterialButton b=new MaterialButton(this);
        b.setText(title);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setLetterSpacing(0);
        b.setMinWidth(0);
        b.setMinHeight(dp(48));
        b.setPadding(dp(8),dp(10),dp(8),dp(10));
        b.setInsetTop(0);
        b.setInsetBottom(0);
        b.setCornerRadius(dp(14));
        b.setStateListAnimator(null);
        b.setElevation(0);
        b.setIconResource(symbol);
        b.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        b.setIconSize(dp(20));
        b.setOnClickListener(action);
        return b;
    }
    private void tint(MaterialButton button,int bg,int ink) {
        button.setTextColor(ink);
        button.setIconTint(android.content.res.ColorStateList.valueOf(ink));
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(bg));
    }
    private TextView row(LinearLayout list,int title,int symbol,int tone,View.OnClickListener action) {
        LinearLayout line=stack(true);
        line.setPadding(dp(15),dp(12),dp(13),dp(12));
        line.setMinimumHeight(dp(61));
        ImageView glyph=icon(symbol,tone,34);
        glyph.setBackground(box((tone&0xffffff)|0x1a000000,10));
        glyph.setPadding(dp(7),dp(7),dp(7),dp(7));
        line.addView(glyph);
        TextView name=text(getString(title),15,FG,true);
        name.setPadding(dp(11),0,dp(6),0);
        line.addView(name,new LinearLayout.LayoutParams(0,WRAP,1));
        TextView value=text("",14,MUTED,false);
        value.setMaxWidth(dp(120));
        value.setMaxLines(2);
        value.setEllipsize(android.text.TextUtils.TruncateAt.END);
        value.setGravity(Gravity.END);
        value.setPadding(0,0,dp(6),0);
        line.addView(value);
        line.addView(icon(R.drawable.ic_next,0xff798298,17));
        clickable(line,action);
        if (list.getChildCount()>0) {
            View divider=new View(this);
            divider.setBackgroundColor(0xff2d3240);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH,1);
            lp.leftMargin=dp(60);
            lp.rightMargin=dp(16);
            list.addView(divider,lp);
        }
        add(list,line,0);
        return value;
    }
    private EditText input(int hint,int type) {
        EditText field=new EditText(this);
        field.setSingleLine();
        field.setHint(hint);
        field.setInputType(InputType.TYPE_CLASS_TEXT|type);
        field.setTextSize(15);
        field.setSaveEnabled(false);
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        server.addView(field,MATCH,dp(56));
        return field;
    }
    private FrameLayout preview(TextView caption,boolean badge) {
        FrameLayout frame=new FrameLayout(this) {
            @Override protected void onMeasure(int width,int height) {
                int h=Math.round(MeasureSpec.getSize(width)*.55f);
                super.onMeasure(width,MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));
            }
        };
        frame.setBackground(box(SURFACE,20));
        frame.setClipToOutline(true);
        frame.addView(new SunsetView(this),MATCH,MATCH);
        if (badge) {
            status=text("",12,FG,true);
            status.setPadding(dp(10),dp(5),dp(10),dp(5));
            status.setBackground(box(0x8c101222,16));
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(WRAP,WRAP,Gravity.TOP|Gravity.START);
            lp.leftMargin=lp.topMargin=dp(12);
            frame.addView(status,lp);
            frame.setContentDescription(getString(R.string.customize));
            clickable(frame,v->customize());
        }
        caption.setText(examples[language]);
        CaptionStyle.apply(caption);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(WRAP,WRAP,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin=dp(17);
        lp.leftMargin=lp.rightMargin=dp(8);
        frame.addView(caption,lp);
        return frame;
    }
    private LinearLayout header() {
        LinearLayout bar=stack(true);
        bar.addView(icon(R.drawable.ic_mark,0,31));
        TextView brand=text(getString(R.string.app_name),23,FG,true);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLetterSpacing(-.035f);
        brand.setPadding(dp(10),0,0,0);
        bar.addView(brand,new LinearLayout.LayoutParams(0,WRAP,1));
        ImageView help=icon(R.drawable.ic_help,MUTED,48);
        help.setPadding(dp(12),dp(12),dp(12),dp(12));
        help.setContentDescription(getString(R.string.guide));
        clickable(help,v->new AlertDialog.Builder(this).setTitle(R.string.guide)
                .setMessage(getString(R.string.help)+"\n\n"+getString(R.string.local)+"\n\n"+getString(R.string.credits))
                .setPositiveButton(android.R.string.ok,null).show());
        bar.addView(help);
        return bar;
    }
    private void choose(int title,String[] options,int selection,java.util.function.IntConsumer action) {
        new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(options,selection,(dialog,pos)->{
            dialog.dismiss();
            if (selection!=pos) action.accept(pos);
        }).setNegativeButton(android.R.string.cancel,null).show();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getPreferences(0);
        voice=state==null?prefs.getBoolean("audio",true):state.getBoolean("voice",true);
        language=prefs.getInt("target",Locale.getDefault().getLanguage().equals("ko")?0:1);
        languages=new String[LANGS.length];
        for (int i=0;i<LANGS.length;i++) languages[i]=Locale.forLanguageTag(LANGS[i]).getDisplayLanguage();
        engines=getResources().getStringArray(R.array.engines);
        examples=getResources().getStringArray(R.array.examples);
        getWindow().setDecorFitsSystemWindows(false);
        ScrollView scroll=new ScrollView(this);
        scroll.setOnApplyWindowInsetsListener((v,w)->{
            Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(i.left,i.top,i.right,i.bottom);
            return w;
        });
        boolean wide=getResources().getConfiguration().screenWidthDp>=700;
        LinearLayout root=stack(false);
        root.setPadding(dp(20),dp(10),dp(20),dp(22));
        FrameLayout.LayoutParams wrap=new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        scroll.addView(root,wrap);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int width=Math.min(dp(wide?980:500),v.getWidth()-v.getPaddingLeft()-v.getPaddingRight());
            if (width>0 && wrap.width!=width) { wrap.width=width; root.setLayoutParams(wrap); }
        });
        setContentView(scroll);
        add(root,header(),0);
        LinearLayout content=stack(wide),left=stack(false),right=stack(false);
        content.setGravity(Gravity.TOP);
        add(root,content,14);
        if (wide) {
            content.addView(left,new LinearLayout.LayoutParams(0,WRAP,1));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,WRAP,1);
            lp.leftMargin=dp(28);
            content.addView(right,lp);
        } else { add(content,left,0); add(content,right,20); }
        sample=new TextView(this);
        add(left,preview(sample,true),0);
        LinearLayout modes=stack(true);
        modes.setBackground(box(SURFACE,16));
        modes.setPadding(dp(4),dp(4),dp(4),dp(4));
        audioButton=button(R.string.audio,R.drawable.ic_wave,v->mode(true));
        screenButton=button(R.string.screen,R.drawable.ic_scan,v->mode(false));
        for (MaterialButton b:new MaterialButton[]{audioButton,screenButton}) {
            modes.addView(b,new LinearLayout.LayoutParams(0,WRAP,1));
        }
        add(left,modes,18);
        TextView heading=text(getString(R.string.settings_label),14,MUTED,true);
        heading.setPadding(dp(3),0,0,0);
        add(right,heading,0);
        LinearLayout list=stack(false);
        list.setBackground(box(SURFACE,19));
        list.setClipToOutline(true);
        add(right,list,9);
        languageValue=row(list,R.string.target,R.drawable.ic_globe,MINT,v->
                choose(R.string.target,languages,language,pos->{
                    settingsChanged();
                    language=pos;
                    prefs.edit().putInt("target",pos).apply();
                    update();
                }));
        engineValue=row(list,R.string.engine,R.drawable.ic_chip,0xffb3a2ff,v->
                choose(R.string.engine,engines,current,this::select));
        styleValue=row(list,R.string.appearance,R.drawable.ic_type,0xffffb480,v->customize());
        server=stack(false);
        server.setBackground(box(SURFACE,16));
        server.setPadding(dp(12),dp(8),dp(12),dp(8));
        add(right,server,12);
        address=input(R.string.endpoint,InputType.TYPE_TEXT_VARIATION_URI);
        model=input(R.string.model,InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        key=input(R.string.key,InputType.TYPE_TEXT_VARIATION_PASSWORD);
        privacy=text("",13,MUTED,false);
        privacy.setGravity(Gravity.CENTER);
        add(right,privacy,14);
        start=button(R.string.start,R.drawable.ic_play,v->{
            if (CaptionService.isRunning()) stopService(new Intent(this,CaptionService.class));
            else begin();
        });
        start.setMinHeight(dp(58));
        start.setTextSize(17);
        start.setCornerRadius(dp(17));
        add(right,start,16);
        MaterialButton youtube=button(R.string.youtube,R.drawable.ic_video,v->{
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/"))
                        .setPackage("com.google.android.youtube"));
            } catch (ActivityNotFoundException e) { message(R.string.no_youtube); }
        });
        tint(youtube,Color.TRANSPARENT,MUTED);
        add(right,youtube,6);
        select(prefs.getInt("engine",0));
    }
    private void mode(boolean audio) {
        if (voice==audio) return;
        settingsChanged();
        voice=audio;
        prefs.edit().putBoolean("audio",audio).apply();
        update();
    }
    private void update() {
        boolean live=CaptionService.isRunning();
        status.setText(live?R.string.live_now:R.string.preview);
        status.setTextColor(live?MINT:FG);
        languageValue.setText(languages[language]);
        engineValue.setText(engines[current]);
        SharedPreferences style=CaptionStyle.preferences(this);
        styleValue.setText(getString(R.string.style_summary,style.getInt("size",18),style.getInt("opacity",76)));
        CaptionStyle.apply(sample);
        sample.setText(examples[language]);
        for (MaterialButton b:new MaterialButton[]{audioButton,screenButton}) {
            boolean selected=(b==audioButton)==voice;
            tint(b,selected?0xff204039:Color.TRANSPARENT,selected?MINT:MUTED);
            b.setSelected(selected);
        }
        privacy.setText(current!=0?R.string.external:voice?R.string.on_device_note:R.string.screen_note);
        start.setText(live?R.string.stop:!Settings.canDrawOverlays(this)?R.string.overlay:
                voice?R.string.start:R.string.ocr_start_button);
        start.setIconResource(live?R.drawable.ic_stop:R.drawable.ic_play);
        tint(start,live?0xffffb4ab:MINT,0xff0b1c1c);
    }
    private void customize() {
        com.google.android.material.bottomsheet.BottomSheetDialog sheet=
                new com.google.android.material.bottomsheet.BottomSheetDialog(this);
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=stack(false);
        body.setPadding(dp(22),dp(16),dp(22),dp(28));
        scroll.addView(body);
        LinearLayout top=stack(true);
        top.addView(text(getString(R.string.customize),20,FG,true),new LinearLayout.LayoutParams(0,WRAP,1));
        MaterialButton reset=button(R.string.reset,0,v->{});
        tint(reset,Color.TRANSPARENT,MINT);
        top.addView(reset);
        add(body,top,0);
        TextView example=new TextView(this);
        add(body,preview(example,false),10);
        SharedPreferences prefs=CaptionStyle.preferences(this);
        SeekBar size=slider(body,R.string.text_size,"size",14,30,18,"sp",example);
        SeekBar opacity=slider(body,R.string.backdrop,"opacity",0,100,76,"%",example);
        LinearLayout palette=stack(true);
        palette.addView(text(getString(R.string.text_color),15,FG,true),new LinearLayout.LayoutParams(0,WRAP,1));
        int[] labels={R.string.white,R.string.yellow,R.string.mint};
        for (int i=0;i<labels.length;i++) {
            int index=i;
            ImageView swatch=icon(R.drawable.ic_check,0xff13212a,48);
            swatch.setContentDescription(getString(labels[i]));
            swatch.setPadding(dp(14),dp(14),dp(14),dp(14));
            swatch.setBackground(new android.graphics.drawable.InsetDrawable(box(CaptionStyle.COLORS[i],24),dp(6)));
            swatch.setOnClickListener(v->{
                prefs.edit().putInt("color",index).apply();
                for (int j=1;j<palette.getChildCount();j++) {
                    ImageView choice=(ImageView)palette.getChildAt(j);
                    choice.setImageAlpha(j==index+1?255:0);
                    choice.setSelected(j==index+1);
                }
                CaptionStyle.apply(example);
                update();
            });
            palette.addView(swatch);
        }
        int selected=prefs.getInt("color",0);
        for (int i=0;i<labels.length;i++) {
            ImageView choice=(ImageView)palette.getChildAt(i+1);
            choice.setImageAlpha(i==selected?255:0);
            choice.setSelected(i==selected);
        }
        add(body,palette,10);
        reset.setOnClickListener(v->{
            size.setProgress(18);
            opacity.setProgress(76);
            palette.getChildAt(1).performClick();
        });
        add(body,button(R.string.done,0,v->sheet.dismiss()),16);
        sheet.setContentView(scroll);
        sheet.getBehavior().setMaxWidth(dp(500));
        sheet.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
        sheet.getWindow().setDimAmount(.94f);
        sheet.show();
    }
    private SeekBar slider(LinearLayout body,int name,String key,int min,int max,int initial,String suffix,TextView demo) {
        TextView label=text("",15,FG,true);
        add(body,label,14);
        SeekBar bar=new SeekBar(this);
        bar.setMin(min);
        bar.setMax(max);
        bar.setProgress(CaptionStyle.preferences(this).getInt(key,initial));
        bar.setContentDescription(getString(name));
        label.setText(getString(R.string.slider_value,getString(name),bar.getProgress(),suffix));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
            public void onProgressChanged(SeekBar b,int value,boolean user) {
                CaptionStyle.preferences(MainActivity.this).edit().putInt(key,value).apply();
                label.setText(getString(R.string.slider_value,getString(name),value,suffix));
                CaptionStyle.apply(demo);
                update();
            }
        });
        body.addView(bar,MATCH,dp(48));
        return bar;
    }
    @Override protected void onStart() {
        super.onStart();
        CaptionService.onStateChange=this::update;
    }
    @Override protected void onStop() {
        CaptionService.onStateChange=null;
        super.onStop();
    }
    private void settingsChanged() {
        if (stopService(new Intent(this,CaptionService.class))) message(R.string.stopped);
    }
    private void select(int index) {
        if (index==current) return;
        if (current!=-1) settingsChanged();
        current=index;
        prefs.edit().putInt("engine",index).apply();
        server.setVisibility(index==0?View.GONE:View.VISIBLE);
        model.setVisibility(index==3?View.GONE:View.VISIBLE);
        update();
        key.setText("");
        address.setText(prefs.getString("url"+index,URLS[index]));
        model.setText(prefs.getString("model"+index,""));
    }
    private void message(int resource) { Toast.makeText(this,resource,Toast.LENGTH_LONG).show(); }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("voice",voice);
        super.onSaveInstanceState(state);
    }
    @Override protected void onResume() {
        super.onResume();
        update();
    }
    private void begin() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
            return;
        }
        if (voice && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},1);
            return;
        }
        if (current==0) { pending=null; share(); return; }
        final ServerTranslator selected;
        try {
            selected=new ServerTranslator(ServerTranslator.Protocol.values()[current-1],
                    address.getText().toString(),model.getText().toString(),key.getText().toString());
        } catch (IllegalArgumentException e) { message(R.string.invalid); return; }
        new AlertDialog.Builder(this).setTitle(R.string.confirm)
                .setMessage(getString(voice?R.string.share_voice:R.string.share_screen,selected.endpoint.toString()))
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(R.string.start,(d,w)->{
                    pending=selected;
                    prefs.edit().putString("url"+current,selected.endpoint.toString())
                            .putString("model"+current,model.getText().toString().trim()).apply();
                    key.setText("");
                    share();
                }).show();
    }
    private void share() {
        stopService(new Intent(this,CaptionService.class));
        startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),2);
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results) {
        super.onRequestPermissionsResult(code,names,results);
        if (results.length>0 && results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED) begin();
        else message(R.string.permission);
    }
    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if (code==2 && result==RESULT_OK && data!=null) {
            if (current!=0 && pending==null) { message(R.string.restart); return; }
            Intent service=new Intent(this,CaptionService.class).putExtra("grant",data)
                    .putExtra("audio",voice).putExtra("target",LANGS[language]);
            if (pending!=null) service.putExtra("session",CaptionService.stage(pending));
            startForegroundService(service);
            if (voice) moveTaskToBack(true);
        }
        pending=null;
    }
}
