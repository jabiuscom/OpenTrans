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

    private View find(View root,String value) {
        if (root instanceof TextView && value.contentEquals(((TextView)root).getText())) return root;
        if (root instanceof ViewGroup) {
            ViewGroup parent=(ViewGroup)root;
            for(int k=0;k<parent.getChildCount();k++) {
                View item=find(parent.getChildAt(k),value);
                if (item!=null) return item;
            }
        }
        return null;
    }
    @Test public void preview() throws Exception {
        Instrumentation.ActivityMonitor monitor=i.addMonitor(MainActivity.class.getName(),null,false);
        i.getTargetContext().startActivity(new Intent(i.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        Activity a=monitor.waitForActivityWithTimeout(8000);
        i.removeMonitor(monitor);
        assertNotNull(a);
        Thread.sleep(1200);
        i.runOnMainSync(()->{
            View root=a.findViewById(android.R.id.content);
            assertNotNull(find(root,a.getString(R.string.audio)));
            assertNotNull(find(root,a.getString(R.string.screen)));
            assertNotNull(find(root,a.getString(R.string.target)));
            ((View)find(root,a.getString(R.string.appearance)).getParent()).performClick();
        });
        Thread.sleep(1200);
        i.runOnMainSync(()->{
            for (View view:WindowInspector.getGlobalWindowViews()) {
                View done=find(view,a.getString(R.string.done));
                if (done!=null) {
                    assertNotNull(find(view,a.getString(R.string.text_color)));
                    done.performClick();
                    return;
                }
            }
            fail("No style panel");
        });
    }
}
