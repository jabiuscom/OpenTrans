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
    private SharedPreferences prefs;
    private LinearLayout panel,server;
    private Spinner engine,target;
    private EditText address,model,key;
    private TextView privacy;
    private MaterialButton start;
    private boolean voice=true;
    private int current=-1;
    private ServerTranslator pending;

    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private TextView label(int value,int size,boolean bold) {
        TextView t=new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(bold?0xff102f2a:0xff455e58);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(bold?16:8),0,dp(6));
        t.setLineSpacing(dp(3),1);
        panel.addView(t);
        return t;
    }
    private MaterialButton button(int title,boolean primary,View.OnClickListener listener) {
        MaterialButton b=primary?new MaterialButton(this):new MaterialButton(this,null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(title);
        b.setOnClickListener(listener);
        panel.addView(b,-1,dp(primary?66:58));
        return b;
    }
    private Spinner menu(int title,String[] choices,int selection) {
        TextView caption=label(title,16,true);
        Spinner s=new Spinner(this);
        s.setId(View.generateViewId());
        caption.setLabelFor(s.getId());
        ArrayAdapter<String> items=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);
        items.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(items);
        s.setSelection(selection);
        panel.addView(s,-1,dp(50));
        return s;
    }
    private EditText input(int hint,int type) {
        EditText field=new EditText(this);
        field.setSingleLine();
        field.setHint(hint);
        field.setInputType(InputType.TYPE_CLASS_TEXT|type);
        field.setTextSize(15);
        field.setSaveEnabled(false);
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        server.addView(field,-1,dp(56));
        return field;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getPreferences(0);
        ScrollView scroll=new ScrollView(this);
        scroll.setOnApplyWindowInsetsListener((v,w)->{
            Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(i.left,i.top,i.right,i.bottom);
            return w;
        });
        panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24),dp(16),dp(24),dp(32));
        scroll.addView(panel);
        setContentView(scroll);
        label(R.string.app_name,16,true).setTextColor(0xff006653);
        label(R.string.title,28,true);
        label(R.string.intro,15,false);
        String[] languages=new String[LANGS.length];
        for (int i=0;i<LANGS.length;i++) languages[i]=Locale.forLanguageTag(LANGS[i]).getDisplayLanguage();
        int defaultLanguage=Locale.getDefault().getLanguage().equals("ko")?0:1;
        target=menu(R.string.target,languages,prefs.getInt("target",defaultLanguage));
        engine=menu(R.string.engine,getResources().getStringArray(R.array.engines),prefs.getInt("engine",0));
        server=new LinearLayout(this);
        server.setOrientation(LinearLayout.VERTICAL);
        panel.addView(server);
        address=input(R.string.endpoint,InputType.TYPE_TEXT_VARIATION_URI);
        model=input(R.string.model,InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        key=input(R.string.key,InputType.TYPE_TEXT_VARIATION_PASSWORD);
        privacy=label(R.string.local,14,false);
        start=button(R.string.start,true,v->{voice=true;begin();});
        button(R.string.stop,false,v->stopService(new Intent(this,CaptionService.class)));
        button(R.string.youtube,false,v->{
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/"))
                        .setPackage("com.google.android.youtube"));
            } catch (ActivityNotFoundException e) { message(R.string.no_youtube); }
        });
        label(R.string.help,14,false);
        button(R.string.ocr,false,v->{voice=false;begin();});
        label(R.string.credits,12,false);
        select(engine.getSelectedItemPosition());
        engine.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent,View v,int pos,long id) { select(pos); }
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        target.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent,View v,int pos,long id) {
                if (prefs.getInt("target",defaultLanguage)!=pos) {
                    settingsChanged();
                    prefs.edit().putInt("target",pos).apply();
                }
            }
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        if (state!=null) voice=state.getBoolean("voice",true);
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
        privacy.setText(index==0?R.string.local:R.string.external);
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
        start.setText(Settings.canDrawOverlays(this)?R.string.start:R.string.overlay);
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
                    .putExtra("audio",voice).putExtra("target",LANGS[target.getSelectedItemPosition()]);
            if (pending!=null) service.putExtra("session",CaptionService.stage(pending));
            startForegroundService(service);
            if (voice) moveTaskToBack(true);
        }
        pending=null;
    }
}
