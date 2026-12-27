package com.jabius.autotrans;

import android.app.*;
import android.content.Intent;
import android.view.*;
import android.view.inspector.WindowInspector;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;

public class DesignTest {
    private final Instrumentation i=InstrumentationRegistry.getInstrumentation();
    private Activity activity;

    private View find(View root,int id) {
        String value=activity.getString(id);
        if (root instanceof TextView && value.contentEquals(((TextView)root).getText())) return root;
        if (value.equals(root.getContentDescription())) return root;
        if (root instanceof ViewGroup) {
            ViewGroup parent=(ViewGroup)root;
            for(int k=0;k<parent.getChildCount();k++) {
                View item=find(parent.getChildAt(k),id);
                if (item!=null) return item;
            }
        }
        return null;
    }
    private View dialog(int id) {
        for(View view:WindowInspector.getGlobalWindowViews()) {
            if (find(view,id)!=null) return view;
        }
        throw new AssertionError("Missing panel "+activity.getString(id));
    }
    private void click(View view) {
        while(!view.isClickable()) view=(View)view.getParent();
        assertTrue(view.performClick());
    }
    private void launch() throws Exception {
        Instrumentation.ActivityMonitor monitor=i.addMonitor(MainActivity.class.getName(),null,false);
        i.getTargetContext().startActivity(new Intent(i.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        activity=monitor.waitForActivityWithTimeout(8000);
        i.removeMonitor(monitor);
        assertNotNull(activity);
        Thread.sleep(800);
    }
    @Test public void routes() throws Exception {
        launch();
        i.runOnMainSync(()->{
            View root=activity.findViewById(android.R.id.content);
            assertNotNull(find(root,R.string.target));
            assertNull(find(root,R.string.appearance));
            click(find(root,R.string.engine));
        });
        Thread.sleep(800);
        i.runOnMainSync(()->{
            View panel=dialog(R.string.remote_info);
            assertNotNull(find(panel,R.string.phone));
            assertNotNull(find(panel,R.string.hosted));
            click(find(panel,R.string.nearby));
        });
        Thread.sleep(800);
        i.runOnMainSync(()->{
            View config=dialog(R.string.test);
            assertNotNull(find(config,R.string.protocol));
            assertNotNull(find(config,R.string.models));
            assertNotNull(find(config,R.string.save));
            activity.finish();
        });
    }
    @Test public void offlineLanguages() throws Exception {
        launch();
        i.runOnMainSync(()->click(find(activity.findViewById(android.R.id.content),R.string.settings)));
        Thread.sleep(800);
        i.runOnMainSync(()->click(find(dialog(R.string.offline),R.string.offline)));
        Thread.sleep(800);
        i.runOnMainSync(()->{
            assertNotNull(dialog(R.string.offline_info));
            activity.finish();
        });
    }
    @Test public void preview() throws Exception {
        launch();
        i.runOnMainSync(()->click(find(activity.findViewById(android.R.id.content),R.string.settings)));
        Thread.sleep(800);
        i.runOnMainSync(()->{
            View panel=dialog(R.string.appearance);
            assertNotNull(find(panel,R.string.eco));
            assertNotNull(find(panel,R.string.free));
            assertNotNull(find(panel,R.string.offline));
            assertNotNull(find(panel,R.string.backup));
            assertNotNull(find(panel,R.string.dual));
            click(find(panel,R.string.appearance));
        });
        Thread.sleep(800);
        i.runOnMainSync(()->{
            View panel=dialog(R.string.done);
            assertNotNull(find(panel,R.string.text_color));
            click(find(panel,R.string.done));
            activity.finish();
        });
    }
}
