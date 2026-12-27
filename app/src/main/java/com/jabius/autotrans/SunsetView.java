package com.jabius.autotrans;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.Random;

/** Scalable, offline landscape for judging caption contrast on light and dark areas. */
final class SunsetView extends View {
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final Random random=new Random();
    private Canvas scene;

    SunsetView(Context context) { super(context); }

    private void fill(int color) {
        brush.setShader(null);
        brush.setColor(color);
    }
    private void gradient(int top,int bottom,int... colors) {
        brush.setShader(new LinearGradient(0,top,0,bottom,colors,null,Shader.TileMode.CLAMP));
        scene.drawRect(0,top,800,bottom,brush);
    }
    private void shape(int color,float... points) {
        fill(color);
        path.reset();
        path.moveTo(points[0],points[1]);
        for (int i=2;i<points.length;i+=2) path.lineTo(points[i],points[i+1]);
        path.close();
        scene.drawPath(path,brush);
    }
    private void pine(float x,float y,float h,int color) {
        fill(color);
        scene.drawRect(x-h*.016f,y-h,x+h*.016f,y,brush);
        for (int i=1;i<7;i++) {
            float half=h*(.035f+.018f*i), edge=y-h+i*h*.148f;
            shape(color,x-half,edge,x,edge-h*.25f,x+half,edge,x,edge-h*.02f);
        }
    }
    private void bird(int x,int y,float scale) {
        scene.save();
        scene.translate(x,y);
        scene.scale(scale,scale);
        fill(0xff393053);
        path.reset();
        path.moveTo(-15,-6);
        path.quadTo(-4,-6,0,0);
        path.quadTo(6,-8,16,-8);
        path.quadTo(5,-4,0,4);
        path.quadTo(-7,-3,-15,-6);
        scene.drawPath(path,brush);
        scene.restore();
    }
    @Override protected void onDraw(Canvas canvas) {
        scene=canvas;
        random.setSeed(53);
        canvas.save();
        canvas.scale(getWidth()/800f,getHeight()/440f);
        gradient(0,274,0xff383d81,0xff886db4,0xffec8b97,0xffffc082,0xffffdd98);
        for(int i=0;i<50;i++) {
            fill(0x90ffe9db);
            canvas.drawCircle(random.nextFloat()*800,random.nextFloat()*100,random.nextFloat()*1.6f,brush);
        }
        brush.setShader(new RadialGradient(307,187,187,0xffffc084,0x00ffb881,Shader.TileMode.CLAMP));
        brush.setAlpha(230);
        canvas.drawRect(0,0,800,272,brush);
        fill(0xffffefb2);
        canvas.drawCircle(307,188,52,brush);
        shape(0x77ffb8af,0,114,118,110,164,116,212,115,244,119,0,123);
        shape(0x65ffbbb0,480,95,583,87,631,90,722,79,800,81,800,94);
        shape(0x90ffcb9b,117,161,245,156,264,159,327,161,204,164);
        shape(0x80ffe2b6,292,183,463,178,555,184,347,186);
        shape(0xffc47b91,0,220,104,185,181,213,235,210,305,236,360,227,456,184,495,195,566,153,649,174,800,143,800,286,0,286);
        shape(0xff8c6186,0,186,56,167,103,181,146,204,182,211,250,238,336,252,415,238,515,210,567,196,642,200,780,176,800,200,800,290,0,290);
        shape(0xff544679,0,193,84,212,117,229,208,245,238,259,385,267,488,239,537,234,665,192,800,185,800,288,0,288);
        gradient(268,440,0xfffcac94,0xff9873ab,0xff58548f,0xff222d56);
        for(int i=0;i<420;i++) {
            float x=random.nextFloat()*800,y=268+random.nextFloat()*172;
            fill(random.nextBoolean()?0x37ffdbb1:0x36393365);
            canvas.drawRect(x,y,x+random.nextFloat()*80,y+1.5f,brush);
        }
        for(int i=0;i<63;i++){
            float x=307+(random.nextFloat()-.5f)*(50+i*1.4f);
            fill(Color.argb(225-i*3,255,228,145));
            float w=random.nextFloat()*40+4;
            canvas.drawRect(x-w,269+i*2,x+w,271+i*2,brush);
        }
        int ink=0xff26294f;
        shape(ink,431,272,500,256,555,242,575,231,612,229,661,211,800,180,800,286,539,278);
        for(int i=0;i<62;i++) {
            float x=643+random.nextFloat()*160;
            pine(x,227-(x-643)*.24f,12+random.nextFloat()*55,ink);
        }
        // Lighthouse on the far shore.
        shape(0xffffe1b6,566,234,576,152,592,152,602,234);
        shape(0xff995580,585,152,592,152,602,234,585,234);
        shape(0xffb85065,571,194,573,178,595,178,597,194);
        fill(ink);
        canvas.drawRect(571,128,597,154,brush);
        canvas.drawRect(565,151,603,157,brush);
        canvas.drawRect(582,106,585,122,brush);
        shape(ink,566,130,584,114,602,130);
        fill(0xffffdc87);
        canvas.drawRect(575,133,593,148,brush);
        shape(0x45fff5bc,575,133,375,104,375,155,575,148);
        bird(402,133,.95f);
        bird(438,110,.65f);
        bird(376,99,.5f);
        int near=0xff111b35;
        shape(near,0,240,105,279,163,311,220,319,96,337,0,369);
        for(int i=0;i<38;i++) {
            float x=random.nextFloat()*164;
            pine(x,285+x*.19f,(190-x)*(.32f+random.nextFloat()*.7f),near);
        }
        shape(0xff10182d,0,351,81,345,208,422,367,440,0,440);
        shape(0xff10182d,800,288,733,312,644,385,533,402,392,440,800,440);
        for(int i=0;i<14;i++) pine(800-i*8,390,random.nextFloat()*105+100-i*9,0xff10182d);
        fill(0xffffffff);
        gradient(310,440,0x00051021,0x7d071020);
        canvas.restore();
        scene=null;
    }
}
