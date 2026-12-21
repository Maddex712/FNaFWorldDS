package com.refreshed.androidport;

import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** Shown only before the game's first character preview. */
final class PartyIntro extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF target=new RectF();
    PartyIntro(DualActivity a){
        super(a);
        paint.setTypeface(PauseArt.face(a));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setShadowLayer(3,2,3,0xff081532);
    }
    private void line(Canvas c,String text,int y,int size,int color){
        paint.setColor(color);paint.setTextSize(size);
        c.drawText(text,623,y,paint);
    }
    @Override protected void onDraw(Canvas c){
        float k=Math.min(getWidth()/854f,getHeight()/480f);
        c.translate((getWidth()-854*k)/2,(getHeight()-480*k)/2);
        c.scale(k,k);
        PauseArt art=PauseArt.current();
        if(art!=null){
            int n=(int)(SystemClock.uptimeMillis()/100%22);
            Bitmap b=art.wave[Math.min(n,22-n)];
            float w=602;
            target.set(-144,480-w*b.getHeight()/b.getWidth(),w-144,480);
            c.drawBitmap(b,null,target,paint);
        }
        line(c,"Choose a character",129,39,Color.WHITE);
        line(c,"Tap a portrait to see stats and moves.",176,23,0xffcbeaff);
        line(c,"Drag a portrait onto a team slot.",210,23,0xffcbeaff);
        line(c,"Drag teammates to swap places.",244,23,0xffcbeaff);
        line(c,"L / R    Change page",294,26,0xffffdd68);
        line(c,"Y    Inspect moves",337,26,Color.WHITE);
        line(c,"X    Done",380,26,Color.WHITE);
        postInvalidateDelayed(95);
    }
}
