package com.refreshed.androidport;

import android.os.SystemClock;
import android.view.*;
import java.util.*;
import Objects.CObject;

/** One Android touch stream. Each simultaneous physical action keeps its
 * own pointer id until it is lifted, including movement while firing. */
final class NativePad {
    private final DualActivity host;
    private final GameDeck deck;
    private final ArrayList<Contact> fingers=new ArrayList<>();
    private long start;
    private int arrows;
    private static final class Contact {
        int id;
        float x,y;
        long time;
        boolean releasing;
        Contact(int code,float x,float y){id=code;this.x=x;this.y=y;time=SystemClock.uptimeMillis();}
    }
    NativePad(DualActivity host,GameDeck deck){this.host=host;this.deck=deck;}
    private Contact contact(int id){
        for(Contact c:fingers)if(c.id==id)return c;
        return null;
    }
    private void send(int action){
        int count=fingers.size();
        MotionEvent.PointerProperties[] props=new MotionEvent.PointerProperties[count];
        MotionEvent.PointerCoords[] coords=new MotionEvent.PointerCoords[count];
        for(int i=0;i<count;i++){
            Contact c=fingers.get(i);
            props[i]=new MotionEvent.PointerProperties();
            props[i].id=c.id;props[i].toolType=MotionEvent.TOOL_TYPE_FINGER;
            coords[i]=new MotionEvent.PointerCoords();
            coords[i].x=host.viewportX+c.x*host.scaleX;coords[i].y=host.viewportY+c.y*host.scaleY;
            coords[i].pressure=1;coords[i].size=.1f;
        }
        MotionEvent event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,count,props,coords,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
        try{host.sendNative(event);}finally{event.recycle();}
    }
    private void begin(int id,float x,float y){
        Contact prev=contact(id);
        if(prev!=null){prev.releasing=false;return;}
        int index=fingers.size();
        if(index==0)start=SystemClock.uptimeMillis();
        fingers.add(new Contact(id,x,y));
        send(index==0?MotionEvent.ACTION_DOWN:MotionEvent.ACTION_POINTER_DOWN|(index<<8));
    }
    private void end(int id,boolean immediate){
        Contact c=contact(id);
        if(c==null||c.releasing)return;
        long remaining=60-(SystemClock.uptimeMillis()-c.time);
        if(!immediate&&remaining>0){
            c.releasing=true;
            host.getWindow().getDecorView().postDelayed(()->{
                if(contact(id)==c&&c.releasing){c.releasing=false;end(id,true);}
            },remaining);
            return;
        }
        int index=fingers.indexOf(c);
        send(fingers.size()==1?MotionEvent.ACTION_UP:MotionEvent.ACTION_POINTER_UP|(index<<8));
        fingers.remove(index);
    }
    void clear(){
        arrows=0;
        if(!fingers.isEmpty()){send(MotionEvent.ACTION_CANCEL);fingers.clear();}
    }
    private void set(int id,boolean held,String... names){
        if(!held){end(id,false);return;}
        for(String name:names){
            CObject control=deck.control(name);
            if(control!=null){begin(id,deck.x(control),deck.y(control));return;}
        }
    }
    void lock(boolean pressed){set(9,pressed,"active 19");}
    boolean game(){
        if(!deck.ready()||host.aiming())return false;
        return !deck.field() && deck.control("mobile touchpad")!=null;
    }
    boolean move(float dx,float dy){
        if(!game())return false;
        CObject pad=deck.control("mobile touchpad");
        if(Math.max(Math.abs(dx),Math.abs(dy))<.28f){end(0,false);return true;}
        float x=deck.x(pad),y=deck.y(pad);
        if(Math.abs(dx)>Math.abs(dy))x+=Math.signum(dx)*64;
        else y+=Math.signum(dy)*64;
        begin(0,x,y);
        Contact c=contact(0);
        c.x=x;c.y=y;send(MotionEvent.ACTION_MOVE);
        return true;
    }
    boolean key(KeyEvent event){
        if(!game())return false;
        int key=event.getKeyCode();boolean pressed=event.getAction()==KeyEvent.ACTION_DOWN;
        if(key>=19&&key<=22){
            int mask=1<<(key-19);
            arrows=pressed?arrows|mask:arrows&~mask;
            return move(((arrows&8)!=0?1:0)-((arrows&4)!=0?1:0),((arrows&2)!=0?1:0)-((arrows&1)!=0?1:0));
        }
        if(key==102&&host.app.currentFrame==31)lock(pressed);
        else if(key==96||key==66){
            int scene=host.app.currentFrame;
            if(scene==20||scene==30)set(5,pressed,scene==20?"active 8":"active 15");
            else set(5,pressed,"mobile touchpad 2","mobile touchpad 3");
        }
        else if(key==99)set(6,pressed,"mobile touchpad 4");
        else if(key==100)set(7,pressed,"mobile touchpad 6");
        else if(key==97)set(8,pressed,"mobile touchpad 5");
        else return false;
        return true;
    }
}
