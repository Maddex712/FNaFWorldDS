package com.refreshed.androidport;

/** The Refreshed atlas covers the entire 12000 x 5000 overworld. */
final class FieldLayout {
    static final float MW=1114,MH=455;
    float width,height,sourceW,sourceH,left,top,markerX,markerY,radius;
    final float[] cx=new float[4],cy=new float[4];
    float buttonW,buttonH;
    void place(float w,float h,boolean overview,float tx,float ty){
        width=w;
        height=overview?w*MH/MW:h*.72f;
        sourceW=overview?MW:Math.min(MW,166*w/h);
        sourceH=sourceW*height/width;
        left=Math.max(0,Math.min(MW-sourceW,tx-sourceW/2));
        top=Math.max(0,Math.min(MH-sourceH,ty-sourceH/2));
        radius=Math.min(w,h)*.022f;
        markerX=Math.min(width-radius,Math.max(radius,(tx-left)*width/sourceW));
        markerY=Math.min(height-radius,Math.max(radius,(ty-top)*height/sourceH));
        buttonW=.236f*w;buttonH=(h-height)*.39f;
        for(int i=0;i<4;i++){cx[i]=(i+.5f)*w/4;cy[i]=height+(h-height)*.77f;}
    }
}
