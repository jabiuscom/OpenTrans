package com.jabius.autotrans;

import android.app.ActivityManager;
import android.content.Context;

/** Do not guess server permission from device capabilities. Only tune local compute. */
final class DevicePolicy {
    static boolean reduced(Context context) {
        ActivityManager manager=context.getSystemService(ActivityManager.class);
        ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(info);
        return CaptionStyle.preferences(context).getBoolean("economy",
                recommend(manager.isLowRamDevice(),info.totalMem,Runtime.getRuntime().availableProcessors()));
    }
    static boolean recommend(boolean lowRam,long bytes,int cores) {
        return lowRam || bytes<4L*1024*1024*1024 || cores<=3;
    }
}
