package com.jabius.autotrans;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.animation.ValueAnimator;

/** The central start control. Wave paths are cached at layout time. */
final class SignalView extends View {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path[] waves=new Path[72];
    private final Path triangle=new Path();
    private final ValueAnimator pulse=ValueAnimator.ofFloat(0,1);
    private Shader wash,lines,core;
    private float x,y,r;
    private boolean live;

    SignalView(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
        pulse.setDuration(1650);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setInterpolator(new AccelerateDecelerateInterpolator());
        pulse.addUpdateListener(a->invalidate());
    }
    void showLive(boolean now) {
        live=now;
        animateIfVisible();
        invalidate();
    }
    private void animateIfVisible() {
        if (live && isShown() && getWindowVisibility()==VISIBLE && ValueAnimator.areAnimatorsEnabled()) {
            if (!pulse.isStarted()) pulse.start();
        } else pulse.cancel();
    }
    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        animateIfVisible();
    }
    @Override protected void onDetachedFromWindow() { pulse.cancel(); super.onDetachedFromWindow(); }
    @Override public CharSequence getAccessibilityClassName() { return "android.widget.Button"; }
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh) {
        x=w*.5f; y=h*.5f;
        r=Math.min(w*.165f,h*.242f);
        wash=new RadialGradient(x,y,r*2.06f,new int[]{0x8036cfca,0x423486ab,0x002b5379},
                new float[]{0,.53f,1},Shader.TileMode.CLAMP);
        lines=new LinearGradient(0,0,w,0,new int[]{0x0077e8f1,0xff6bfad6,0xff39bee5,0xff7686ff,0xffb199ff,0x00877be3},
                new float[]{0,.15f,.34f,.63f,.86f,1},Shader.TileMode.CLAMP);
        core=new LinearGradient(x-r,y-r,x+r,y+r,0xffbdfff2,0xff4cdaca,Shader.TileMode.CLAMP);
        for(int i=0;i<waves.length;i++) {
            Path p=waves[i]=new Path();
            double t=(i%36)/35.0;
            p.moveTo(0,y);
            for(int k=0;k<=240;k++) {
                double u=k/240.0, v=u<.5?u:1-u;
                double envelope=Math.exp(-Math.pow((v-.275)/.163,2));
                double a=(i<36?1:-.74)*envelope*Math.sin((v*14.4-2.9)+t*2.65+(u>.5?.52:0));
                p.lineTo((float)(w*u),(float)(y+(u<.5?-1:1)*r*(a*.99+(t-.5)*.34)));
            }
        }
        triangle.reset();
        triangle.moveTo(x-r*.18f,y-r*.305f);
        triangle.quadTo(x-r*.29f,y-r*.36f,x-r*.29f,y-r*.22f);
        triangle.lineTo(x-r*.29f,y+r*.22f);
        triangle.quadTo(x-r*.29f,y+r*.36f,x-r*.18f,y+r*.305f);
        triangle.lineTo(x+r*.3f,y+r*.075f);
        triangle.quadTo(x+r*.435f,y,x+r*.3f,y-r*.075f);
        triangle.close();
    }
    @Override protected void onDraw(Canvas canvas) {
        if (r<=0) return;
        float motion=live && pulse.isRunning()?(float)pulse.getAnimatedValue():0;
        ink.setStyle(Paint.Style.FILL);
        ink.setShader(wash);
        ink.setAlpha(255);
        canvas.drawCircle(x,y,r*2.06f,ink);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(r*.009f);
        ink.setShader(lines);
        canvas.save();
        canvas.scale(1,1+motion*.13f,x,y);
        for (int i=0;i<waves.length;i++) {
            ink.setAlpha(65+(i%36)*4);
            canvas.drawPath(waves[i],ink);
        }
        canvas.restore();
        ink.setShader(null);
        ink.setColor(0x986fe6dc);
        canvas.drawCircle(x,y,r*(1.14f+motion*.08f),ink);
        ink.setColor(0x3b91ccff);
        canvas.drawCircle(x,y,r*(1.32f+motion*.14f),ink);
        ink.setStyle(Paint.Style.FILL);
        ink.setColor(0xff0d242f);
        canvas.drawCircle(x,y,r*1.09f,ink);
        ink.setShader(live?null:core);
        ink.setColor(live?0xffffaea8:Color.WHITE);
        ink.setAlpha(isPressed()?180:255);
        canvas.drawCircle(x,y,r,ink);
        ink.setShader(null);
        ink.setColor(0xff09212b);
        if (live) canvas.drawRoundRect(x-r*.28f,y-r*.28f,x+r*.28f,y+r*.28f,r*.07f,r*.07f,ink);
        else canvas.drawPath(triangle,ink);
        if (isFocused()) {
            ink.setStyle(Paint.Style.STROKE);
            ink.setColor(Color.WHITE);
            ink.setStrokeWidth(3);
            canvas.drawCircle(x,y,r*1.13f,ink);
        }
    }
}
