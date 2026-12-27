package com.jabius.autotrans;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.TextView;

final class CaptionStyle {
    static final int[] COLORS={0xffffffff,0xffffe391,0xff7cf3d5};
    static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("captions",Context.MODE_PRIVATE);
    }

    static void apply(TextView view) {
        SharedPreferences settings=preferences(view.getContext());
        float density=view.getResources().getDisplayMetrics().density;
        int x=Math.round(12*density), y=Math.round(6*density);
        view.setPadding(x,y,x,y);
        view.setTextSize(settings.getInt("size",18));
        view.setTextColor(COLORS[settings.getInt("color",0)]);
        view.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        view.setGravity(Gravity.CENTER);
        view.setShadowLayer(2*density,0,density,0x99000000);
        view.setLineSpacing(density*2,1);
        GradientDrawable bg=new GradientDrawable();
        bg.setColor((settings.getInt("opacity",76)*255/100<<24) | 0x060a12);
        bg.setCornerRadius(8*density);
        view.setBackground(bg);
    }
}
