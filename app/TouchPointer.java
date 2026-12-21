package com.refreshed.androidport;

import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import static android.view.KeyEvent.*;

/** Full-surface input for native controls outside the scene-specific decks. */
final class TouchPointer extends View {
    private final DualActivity host;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private float x=400,y=240,vx,vy;
    private int dirs,button=-1;
    private boolean active,down,touching,trigger;
    private long last,downAt;
    private int scene;
    private final Runnable end=()->release(false);
    TouchPointer(DualActivity a){
        super(a);host=a;
        ink.setStyle(Paint.Style.STROKE);
        setVisibility(GONE);
    }
    boolean active(){return active;}
    void toggle(){
        if(active){stop();return;}
        if(host.app==null||host.app.appRunningState!=3||host.app.run==null)return;
        host.clearControls();
        scene=host.app.currentFrame;active=true;last=SystemClock.uptimeMillis();
        if(getParent()==null)host.addContentView(this,new ViewGroup.LayoutParams(-1,-1));
        setVisibility(VISIBLE);bringToFront();invalidate();
    }
    void stop(){
        if(!active)return;
        release(true);
        if(touching)host.cancelNativeTouch();
        active=touching=trigger=false;vx=vy=0;dirs=0;button=-1;
        setVisibility(GONE);
    }
    private void position(float xx,float yy){
        x=Math.max(0,Math.min(host.touchWidth()-1,xx));y=Math.max(0,Math.min(479,yy));
        if(down)host.pointer(MotionEvent.ACTION_MOVE,x,y);
        invalidate();
    }
    private void press(int code){
        if(down||touching)return;
        button=code;down=true;downAt=SystemClock.uptimeMillis();
        host.pointer(MotionEvent.ACTION_DOWN,x,y);invalidate();
    }
    private void release(boolean cancel){
        removeCallbacks(end);
        if(!down)return;
        down=false;button=-1;
        host.pointer(cancel?MotionEvent.ACTION_CANCEL:MotionEvent.ACTION_UP,x,y);
        invalidate();
    }
    boolean key(KeyEvent event){
        int code=event.getKeyCode();
        boolean hit=event.getAction()==ACTION_DOWN;
        if(code==KEYCODE_BUTTON_THUMBR){
            if(hit&&event.getRepeatCount()==0)toggle();
            return true;
        }
        if(!active)return false;
        if(code==KEYCODE_BUTTON_B){
            if(hit)stop();
        }else if(code>=KEYCODE_DPAD_UP&&code<=KEYCODE_DPAD_RIGHT){
            int bit=1<<(code-KEYCODE_DPAD_UP);
            dirs=hit?dirs|bit:dirs&~bit;
        }else if(code==KEYCODE_BUTTON_A||code==KEYCODE_ENTER||code==KEYCODE_BUTTON_R2){
            if(hit&&event.getRepeatCount()==0)press(code);
            else if(!hit&&button==code)postDelayed(end,Math.max(0,70-(SystemClock.uptimeMillis()-downAt)));
        }
        return true;
    }
    boolean axes(MotionEvent e){
        float rx=e.getAxisValue(MotionEvent.AXIS_Z),ry=e.getAxisValue(MotionEvent.AXIS_RZ);
        if(Math.hypot(rx,ry)<.2){
            rx=e.getAxisValue(MotionEvent.AXIS_RX);ry=e.getAxisValue(MotionEvent.AXIS_RY);
        }
        if(!active&&Math.hypot(rx,ry)>.45)toggle();
        if(!active)return false;
        if(Math.hypot(rx,ry)<.2){
            rx=e.getX()+e.getAxisValue(MotionEvent.AXIS_HAT_X);
            ry=e.getY()+e.getAxisValue(MotionEvent.AXIS_HAT_Y);
        }
        vx=rx;vy=ry;
        boolean held=Math.max(e.getAxisValue(MotionEvent.AXIS_RTRIGGER),e.getAxisValue(MotionEvent.AXIS_GAS))>.4;
        if(held!=trigger){
            trigger=held;
            if(held)press(KEYCODE_BUTTON_R2);
            else if(button==KEYCODE_BUTTON_R2)release(false);
        }
        return true;
    }
    void tick(){
        if(!active)return;
        if(host.app==null||host.app.currentFrame!=scene||host.app.appRunningState!=3){stop();return;}
        long now=SystemClock.uptimeMillis();
        float dt=Math.min(40,now-last)*.001f;last=now;
        if(touching)return;
        float dx=dirs==0?vx:((dirs&8)!=0?1:0)-((dirs&4)!=0?1:0);
        float dy=dirs==0?vy:((dirs&2)!=0?1:0)-((dirs&1)!=0?1:0);
        float mag=(float)Math.hypot(dx,dy);
        if(mag<.19f)return;
        float gain=Math.min(1,(mag-.19f)/.81f);
        float speed=dirs!=0?235:35+595*gain*gain;
        position(x+dx*dt*speed/mag,y+dy*dt*speed/mag);
    }
    boolean touch(MotionEvent e,float width,float height){
        if(!active||width<=0||height<=0)return false;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){release(true);touching=true;}
        if(!touching)return true;
        position(e.getX()*host.touchWidth()/width,e.getY()*480/height);
        host.mirrorTouch(e,width,height);
        if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP)touching=false;
        invalidate();return true;
    }
    void surface(LiveDisplay s){
        // Edge guides make the entire lower glass a one-to-one touch surface.
        float t=Math.max(3,Math.min(s.w,s.h)*.005f),r=t*3;
        float px=x*s.w/host.touchWidth(),py=y*s.h/480;
        int c=down||touching?0xff73f4ca:0xffffd65b;
        s.rect(0,0,s.w,s.h,0x7708122d);
        for(int i=0;i<2;i++){
            s.rect(0,i*(s.h-t),s.w,t,0xff6899cd);
            s.rect(i*(s.w-t),0,t,s.h,0xff6899cd);
        }
        s.rect(px-r,py-t/2,2*r,t,c);s.rect(px-t/2,py-r,t,2*r,c);
    }
    @Override protected void onDraw(Canvas canvas){
        float px=host.viewportX+(x+OpenGL.WorldView.inset(scene))*host.scaleX,py=host.viewportY+y*host.scaleY;
        float unit=Math.max(1,host.scaleY);
        for(int i=0;i<2;i++){
            ink.setStrokeWidth(unit*(i==0?4:1.8f));
            ink.setColor(i==0?0xff10152a:down||touching?0xff73f4ca:0xffffd65b);
            canvas.drawCircle(px,py,unit*9,ink);
            canvas.drawPoint(px,py,ink);
        }
    }
}
