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
    private static final int MINT=0xff88f0de, FG=0xfff3f5fc, MUTED=0xffa6afc2, SURFACE=0xff151a25;
    private static final int MATCH=-1, WRAP=-2;
    private SharedPreferences prefs;
    private TextView languageValue,engineValue,status,subheading;
    private SignalView signal;
    private boolean voice=true;
    private int route,language;
    private ServerTranslator saved,pending;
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
    private EditText input(LinearLayout server,int hint,int type) {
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
    private FrameLayout preview(TextView caption) {
        FrameLayout frame=new FrameLayout(this) {
            @Override protected void onMeasure(int width,int height) {
                int h=Math.round(MeasureSpec.getSize(width)*.55f);
                super.onMeasure(width,MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));
            }
        };
        frame.setBackground(box(SURFACE,20));
        frame.setClipToOutline(true);
        frame.addView(new SunsetView(this),MATCH,MATCH);
        String original=language==1?examples[0]:examples[1];
        caption.setText((CaptionStyle.preferences(this).getBoolean("dual",true)?original+"\n":"")+examples[language]);
        CaptionStyle.apply(caption);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(WRAP,WRAP,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin=dp(17);
        lp.leftMargin=lp.rightMargin=dp(8);
        frame.addView(caption,lp);
        return frame;
    }
    private LinearLayout header() {
        LinearLayout bar=stack(true);
        bar.setPadding(dp(22),dp(8),dp(12),dp(8));
        bar.addView(icon(R.drawable.ic_mark,0,32));
        TextView brand=text(getString(R.string.app_name),22,FG,true);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLetterSpacing(-.035f);
        brand.setPadding(dp(10),0,0,0);
        bar.addView(brand,new LinearLayout.LayoutParams(0,WRAP,1));
        ImageView settings=icon(R.drawable.ic_settings,FG,48);
        settings.setPadding(dp(12),dp(12),dp(12),dp(12));
        settings.setContentDescription(getString(R.string.settings));
        clickable(settings,v->settings());
        bar.addView(settings);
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
        voice=prefs.getBoolean("audio",true);
        language=prefs.getInt("target",Locale.getDefault().getLanguage().equals("ko")?0:1);
        languages=new String[LANGS.length];
        for (int i=0;i<LANGS.length;i++) languages[i]=Locale.forLanguageTag(LANGS[i]).getDisplayLanguage();
        engines=getResources().getStringArray(R.array.engines);
        examples=getResources().getStringArray(R.array.examples);
        int legacy=prefs.getInt("engine",0);
        route=prefs.getInt("route",legacy==0?0:prefs.getString("url"+legacy,"").startsWith("https://")?2:1);
        getWindow().setDecorFitsSystemWindows(false);
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((v,w)->{
            Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(i.left,i.top,i.right,i.bottom);
            return w;
        });
        boolean wide=getResources().getConfiguration().screenWidthDp>=700;
        LinearLayout root=stack(false);
        FrameLayout.LayoutParams wrap=new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        scroll.addView(root,wrap);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int width=Math.min(dp(wide?980:500),v.getWidth()-v.getPaddingLeft()-v.getPaddingRight());
            if (width>0 && wrap.width!=width) { wrap.width=width; root.setLayoutParams(wrap); }
        });
        setContentView(scroll);
        add(root,header(),0);
        LinearLayout content=stack(wide),left=stack(false),right=stack(false);
        content.setGravity(Gravity.CENTER);
        root.addView(content,new LinearLayout.LayoutParams(MATCH,WRAP,1));
        signal=new SignalView(this);
        status=text("",25,FG,true);
        status.setGravity(Gravity.CENTER);
        subheading=text("",14,MUTED,false);
        subheading.setGravity(Gravity.CENTER);
        View.OnClickListener toggle=v->{
            if (CaptionService.isRunning()) stopService(new Intent(this,CaptionService.class));
            else begin();
        };
        signal.setOnClickListener(toggle);
        status.setOnClickListener(toggle);
        int h=getResources().getConfiguration().screenHeightDp;
        left.addView(signal,MATCH,dp(Math.min(310,Math.max(180,(int)(h*.355f)))));
        add(left,status,0);
        add(left,subheading,6);
        right.setPadding(dp(22),dp(20),dp(22),dp(24));
        if (wide) {
            content.addView(left,new LinearLayout.LayoutParams(0,WRAP,1));
            content.addView(right,new LinearLayout.LayoutParams(0,WRAP,1));
        } else {
            content.addView(left,new LinearLayout.LayoutParams(MATCH,WRAP,1));
            left.setGravity(Gravity.CENTER_VERTICAL);
            add(content,right,0);
        }
        LinearLayout list=stack(false);
        list.setBackground(box(SURFACE,22));
        list.setClipToOutline(true);
        add(right,list,0);
        languageValue=row(list,R.string.target,R.drawable.ic_globe,MINT,v->
                choose(R.string.target,languages,language,pos->{
                    settingsChanged();
                    language=pos;
                    prefs.edit().putInt("target",pos).apply();
                    update();
                }));
        engineValue=row(list,R.string.engine,R.drawable.ic_chip,0xffb3a2ff,v->routes());
        update();
    }
    private void update() {
        boolean live=CaptionService.isRunning();
        boolean access=!Settings.canDrawOverlays(this);
        signal.showLive(live);
        status.setText(live?R.string.stop:access?R.string.access:R.string.start_short);
        signal.setContentDescription(status.getText());
        subheading.setText(live?R.string.hint_live:access?R.string.hint_access:
                voice?R.string.hint_audio:R.string.hint_screen);
        languageValue.setText(languages[language]);
        int provider=prefs.getInt("protocol2",0);
        if (route==2 && provider>=4 && provider<engines.length) engineValue.setText(engines[provider]);
        else engineValue.setText(route==0?R.string.phone:route==1?R.string.nearby:R.string.hosted);
    }

    private final class Sheet {
        final com.google.android.material.bottomsheet.BottomSheetDialog dialog=
                new com.google.android.material.bottomsheet.BottomSheetDialog(MainActivity.this);
        final LinearLayout body=stack(false);
        Sheet(int label) {
            android.widget.ScrollView scroll=new android.widget.ScrollView(MainActivity.this);
            body.setPadding(dp(22),dp(24),dp(22),dp(32));
            scroll.addView(body);
            dialog.setContentView(scroll);
            dialog.getBehavior().setMaxWidth(dp(520));
            dialog.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
            dialog.getWindow().setDimAmount(.78f);
            add(body,text(getString(label),21,FG,true),0);
        }
        void note(int label) { add(body,text(getString(label),14,MUTED,false),6); }
        void show() { dialog.show(); }
    }
    private void setting(Sheet sheet,int label,String pref,boolean initial,boolean restart) {
        Switch control=new Switch(this);
        control.setText(label);
        control.setTextSize(16);
        control.setTextColor(FG);
        control.setMinHeight(dp(50));
        control.setSwitchPadding(dp(12));
        SharedPreferences store=CaptionStyle.preferences(this);
        control.setChecked(store.getBoolean(pref,initial));
        control.setOnCheckedChangeListener((b,checked)->{
            if (restart) settingsChanged();
            store.edit().putBoolean(pref,checked).apply();
        });
        add(sheet.body,control,10);
    }
    private void offline() {
        Sheet panel=new Sheet(R.string.offline);
        panel.note(R.string.offline_info);
        String target=LANGS[language];
        for (int i=0;i<4;i++) {
            if (LANGS[i].equals(target)) continue;
            String source=LANGS[i];
            MaterialButton download=button(R.string.offline,0,v->{});
            String pair=languages[i]+" → "+languages[language];
            download.setText(pair);
            download.setOnClickListener(v->{
                download.setEnabled(false);
                download.setText(getString(R.string.loading)+" "+pair);
                com.google.mlkit.nl.translate.Translator translator=com.google.mlkit.nl.translate.Translation.getClient(
                        new com.google.mlkit.nl.translate.TranslatorOptions.Builder()
                            .setSourceLanguage(source).setTargetLanguage(target).build());
                translator.downloadModelIfNeeded().addOnCompleteListener(task->{
                    translator.close();
                    if (isDestroyed() || !panel.dialog.isShowing()) return;
                    download.setText(task.isSuccessful()?"✓ "+pair:pair);
                    download.setEnabled(!task.isSuccessful());
                    if (!task.isSuccessful()) message(R.string.download_failed);
                });
            });
            add(panel.body,download,10);
        }
        try {
            if (target.equals("ko") && getAssets().list("jako").length>0) {
                setting(panel,R.string.direct_ja,"direct_ja",true,true);
                panel.note(R.string.direct_ja_info);
            }
        } catch (java.io.IOException ignored) { /* Optional assets are absent. */ }
        panel.show();
    }

    private void settings() {
        Sheet sheet=new Sheet(R.string.settings);
        LinearLayout list=stack(false);
        add(sheet.body,list,10);
        row(list,R.string.input,R.drawable.ic_wave,MINT,v->
                choose(R.string.input,new String[]{getString(R.string.audio),getString(R.string.screen)},voice?0:1,pos->{
                    settingsChanged();
                    voice=pos==0;
                    prefs.edit().putBoolean("audio",voice).apply();
                    update();
                    sheet.dialog.dismiss();
                })).setText(voice?R.string.audio:R.string.screen);
        row(list,R.string.appearance,R.drawable.ic_type,0xffffbe97,v->{sheet.dialog.dismiss();customize();});
        row(list,R.string.offline,R.drawable.ic_chip,MINT,v->{sheet.dialog.dismiss();offline();})
                .setText(languages[language]);
        setting(sheet,R.string.dual,"dual",true,false);
        setting(sheet,R.string.eco,"economy",DevicePolicy.reduced(this),true);
        sheet.note(R.string.eco_info);
        setting(sheet,R.string.backup,"backup",true,true);
        sheet.note(R.string.backup_info);
        add(sheet.body,button(R.string.free,0,v->new AlertDialog.Builder(this)
                .setTitle(R.string.free).setMessage(R.string.free_info)
                .setPositiveButton(android.R.string.ok,null)
                .setNeutralButton(R.string.free_guide,(dialog,which)->{
                    try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(getString(R.string.guide_url)))); }
                    catch (ActivityNotFoundException e) { message(R.string.free_info); }
                }).show()),8);
        MaterialButton youtube=button(R.string.youtube,R.drawable.ic_video,v->{
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/"))
                        .setPackage("com.google.android.youtube"));
            } catch (ActivityNotFoundException e) { message(R.string.no_youtube); }
        });
        tint(youtube,Color.TRANSPARENT,MINT);
        add(sheet.body,youtube,12);
        sheet.note(R.string.help);
        if (!voice) sheet.note(R.string.screen_note);
        sheet.note(R.string.credits);
        sheet.show();
    }
    private void routes() {
        Sheet sheet=new Sheet(R.string.engine);
        int[] names={R.string.phone,R.string.nearby,R.string.hosted};
        int[] notes={R.string.local,R.string.nearby_info,R.string.remote_info};
        for (int i=0;i<names.length;i++) {
            int choice=i;
            LinearLayout item=stack(false);
            item.setPadding(dp(16),dp(15),dp(16),dp(15));
            item.setBackground(box(i==route?0xff163332:0xff242935,16));
            LinearLayout name=stack(true);
            name.addView(text(getString(names[i]),17,i==route?MINT:FG,true),new LinearLayout.LayoutParams(0,WRAP,1));
            name.addView(icon(i==route?R.drawable.ic_check:R.drawable.ic_next,MINT,20));
            add(item,name,0);
            add(item,text(getString(notes[i]),14,0xffc0c6d5,false),6);
            clickable(item,v->{
                sheet.dialog.dismiss();
                if (choice==0) {
                    if (route!=0) settingsChanged();
                    saved=null;
                    route=0;
                    prefs.edit().putInt("route",0).apply();
                    update();
                } else configure(choice,false);
            });
            add(sheet.body,item,14);
        }
        sheet.show();
    }
    private ServerTranslator serverFor(int dest,int proto,EditText address,EditText model,EditText key) {
        ServerTranslator result=new ServerTranslator(ServerTranslator.Protocol.values()[proto-1],
                address.getText().toString(),model.getText().toString(),key.getText().toString());
        if (result.isLocal()!=(dest==1)) throw new IllegalArgumentException();
        return result;
    }
    private void configure(int dest,boolean launch) {
        Sheet sheet=new Sheet(dest==1?R.string.nearby:R.string.hosted);
        sheet.note(dest==1?R.string.nearby_info:R.string.remote_info);
        int legacy=prefs.getInt("engine",0);
        int[] protocol={prefs.getInt("protocol"+dest,legacy>0?legacy:dest==1?2:4)};
        LinearLayout server=stack(false);
        add(sheet.body,server,14);
        EditText address=input(server,R.string.endpoint,InputType.TYPE_TEXT_VARIATION_URI);
        EditText model=input(server,R.string.model,InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        EditText key=input(server,R.string.key,InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setVisibility(dest==1?View.GONE:View.VISIBLE);
        TextView result=text("",14,MUTED,false);
        Runnable load=()->{
            int p=protocol[0];
            ServerTranslator.Protocol type=ServerTranslator.Protocol.values()[p-1];
            boolean direct=type.preset!=null;
            address.setVisibility(direct?View.GONE:View.VISIBLE);
            key.setHint(direct?R.string.required_key:R.string.key);
            String prefix=dest+"-"+p;
            String old=prefs.getString("url"+p,"");
            boolean matching=!old.isEmpty() && (old.startsWith("http://127.0.0.1:")==(dest==1));
            address.setText(direct?"":prefs.getString("url"+prefix,matching?old:dest==1?URLS[p]:""));
            model.setText(prefs.getString("model"+prefix,direct?type.preset:matching?prefs.getString("model"+p,""):""));
            model.setVisibility(p==3?View.GONE:View.VISIBLE);
            result.setText("");
            key.setText("");
        };
        load.run();
        LinearLayout selector=stack(false);
        sheet.body.addView(selector,2);
        TextView[] choice=new TextView[1];
        choice[0]=row(selector,R.string.protocol,R.drawable.ic_chip,MINT,v->{
            int[] ids=dest==1?new int[]{1,2,3}:new int[]{4,5,6,1,2,3};
            String[] labels=new String[ids.length];
            int selected=0;
            for (int i=0;i<ids.length;i++) {
                labels[i]=engines[ids[i]];
                if (ids[i]==protocol[0]) selected=i;
            }
            choose(R.string.protocol,labels,selected,pos->{
                protocol[0]=ids[pos];
                choice[0].setText(engines[protocol[0]]);
                load.run();
            });
        });
        choice[0].setText(engines[protocol[0]]);
        if (dest==1) sheet.note(R.string.usb);
        MaterialButton test=button(R.string.test,0,v->{});
        tint(test,Color.TRANSPARENT,MINT);
        add(sheet.body,test,8);
        add(sheet.body,result,0);
        ServerTranslator[] probe={null};
        if (dest==1) {
            MaterialButton models=button(R.string.models,0,v->{});
            add(sheet.body,models,8);
            models.setOnClickListener(v->{
                int id=protocol[0];
                String url=address.getText().toString();
                if (id!=1 && id!=2) { result.setText(R.string.models_error); return; }
                try {
                    ServerTranslator client=new ServerTranslator(ServerTranslator.Protocol.values()[id-1],url,"list","");
                    probe[0]=client;
                    models.setEnabled(false);
                    test.setEnabled(false);
                    result.setText(R.string.testing);
                    new Thread(()->{
                        String[] names;
                        try { names=client.localModels(); }
                        catch (Exception e) { names=new String[0]; }
                        finally { client.close(); }
                        String[] choices=names;
                        runOnUiThread(()->{
                            if (!sheet.dialog.isShowing()) return;
                            models.setEnabled(true);
                            test.setEnabled(true);
                            result.setText("");
                            if (id!=protocol[0] || !url.equals(address.getText().toString())) return;
                            if (choices.length==0) { result.setText(R.string.models_error); return; }
                            choose(R.string.models,choices,-1,pos->model.setText(choices[pos]));
                        });
                    },"LocalModels").start();
                } catch (IllegalArgumentException e) { result.setText(R.string.invalid); }
            });
        }
        sheet.dialog.setOnDismissListener(d->{
            key.setText("");
            if (probe[0]!=null) probe[0].close();
        });
        test.setOnClickListener(v->{
            try {
                ServerTranslator client=serverFor(dest,protocol[0],address,model,key);
                probe[0]=client;
                result.setText(R.string.testing);
                test.setEnabled(false);
                String output=language==1?"ko":LANGS[language];
                new Thread(()->{
                    String msg;
                    try {
                        long started=SystemClock.elapsedRealtime();
                        String answer=client.translate("en",output,"Hello");
                        msg=getString(R.string.test_ok,SystemClock.elapsedRealtime()-started,answer);
                    } catch (Exception e) { msg=getString(R.string.test_fail); }
                    finally { client.close(); }
                    String response=msg;
                    runOnUiThread(()->{
                        if (!sheet.dialog.isShowing()) return;
                        result.setText(response);
                        test.setEnabled(true);
                    });
                },"ConnectionTest").start();
            } catch (IllegalArgumentException e) { result.setText(protocol[0]>=4?R.string.bad_key:R.string.invalid); }
        });
        add(sheet.body,button(R.string.save,0,v->{
            try {
                ServerTranslator client=serverFor(dest,protocol[0],address,model,key);
                settingsChanged();
                saved=client;
                route=dest;
                String prefix=dest+"-"+protocol[0];
                prefs.edit().putInt("route",dest).putInt("protocol"+dest,protocol[0])
                        .putString("url"+prefix,client.endpoint.toString())
                        .putString("model"+prefix,model.getText().toString().trim()).apply();
                key.setText("");
                sheet.dialog.dismiss();
                update();
                if (launch) begin();
            } catch (IllegalArgumentException e) { result.setText(protocol[0]>=4?R.string.bad_key:R.string.invalid); }
        }),10);
        sheet.show();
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
        add(body,preview(example),10);
        SharedPreferences prefs=CaptionStyle.preferences(this);
        SeekBar size=slider(body,R.string.text_size,"size",14,30,18,"sp",example);
        SeekBar opacity=slider(body,R.string.backdrop,"opacity",0,100,76,"%",example);
        SeekBar hold=slider(body,R.string.extra_hold,"extra_hold",0,5,0,getString(R.string.seconds),example);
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
            hold.setProgress(0);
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
    private void message(int resource) { Toast.makeText(this,resource,Toast.LENGTH_LONG).show(); }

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
        if (route==0) { pending=null; share(); return; }
        if (saved==null) { configure(route,true); return; }
        final ServerTranslator selected=saved;
        new AlertDialog.Builder(this).setTitle(R.string.confirm)
                .setMessage(getString(voice?R.string.share_voice:R.string.share_screen,selected.endpoint.toString()))
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(R.string.start,(d,w)->{
                    pending=selected;
                    saved=null;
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
            if (route!=0 && pending==null) { message(R.string.restart); return; }
            Intent service=new Intent(this,CaptionService.class).putExtra("grant",data)
                    .putExtra("backup",CaptionStyle.preferences(this).getBoolean("backup",true))
                    .putExtra("audio",voice).putExtra("target",LANGS[language]);
            if (pending!=null) service.putExtra("session",CaptionService.stage(pending));
            startForegroundService(service);
            if (voice) moveTaskToBack(true);
        }
        pending=null;
    }
}
