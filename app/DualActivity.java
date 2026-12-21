package com.refreshed.androidport;
import android.app.Presentation;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.FrameLayout;
import java.util.*;
import Objects.CObject;
import com.driftdroid.android.dualscreen.*;
import com.refreshed.androidport.RefreshedPause.Page;
import android.media.AudioManager;

public final class DualActivity extends com.refreshed.androidport.Main implements DisplayManager.DisplayListener {
    // The list extension used in combat asks the activity for R.id.list_text1.
    // Resolve resource names against the verified game's resource table while
    // leaving the process identity and all writable storage with Dual.
    private int gameResource(String type,String name){
        int value=getResources().getIdentifier(name,type,"com.refreshed.androidport");
        return value==0?-1:value;
    }
    public int getIDsByName(String name){return gameResource("id",name);}
    public int getGenericIDsByName(String kind,String name){
        return gameResource(kind.substring(kind.lastIndexOf('$')+1),name);
    }
    public int getStringResourceByName(String name){return gameResource("string",name);}
    static final String TAG="WorldDual";
    private DisplayManager displays;
    private Presentation companion;
    private LiveDisplay lower;
    private FrameLayout root;
    private TouchPointer aim;
    private View focus;
    private PartyIntro intro;
    void partyIntro(boolean show){
        if(show&&intro==null){
            intro=new PartyIntro(this);
            addContentView(intro,new FrameLayout.LayoutParams(-1,-1));
        }
        if(intro!=null)intro.setVisibility(show?View.VISIBLE:View.GONE);
    }
    void cursor(CObject slot){
        if(slot==null){if(focus!=null)focus.setVisibility(View.GONE);return;}
        if(focus==null){
            focus=new View(this);
            android.graphics.drawable.GradientDrawable border=new android.graphics.drawable.GradientDrawable();
            border.setStroke(7,0xffffda50);border.setCornerRadius(16);
            focus.setBackground(border);
            addContentView(focus,new FrameLayout.LayoutParams((int)(slot.hoImgWidth*scaleX)+18,(int)(slot.hoImgHeight*scaleY)+18));
        }
        int w=(int)(slot.hoImgWidth*scaleX)+18,h=(int)(slot.hoImgHeight*scaleY)+18;
        if(focus.getLayoutParams().width!=w||focus.getLayoutParams().height!=h)
            focus.setLayoutParams(new FrameLayout.LayoutParams(w,h));
        boolean fifth=deck.split()&&slot.hoX>570;
        int dx=deck.split()?(fifth?-66:266):OpenGL.WorldView.inset(app.currentFrame);
        focus.setX(viewportX+(slot.hoX-slot.hoImgXSpot-app.run.rhWindowX+dx)*scaleX-9);
        focus.setY(viewportY+(slot.hoY-slot.hoImgYSpot-app.run.rhWindowY-(fifth?6:0))*scaleY-9);
        focus.setVisibility(View.VISIBLE);
    }
    private boolean running,blocked,single;
    private final GameDeck deck=new GameDeck(this);
    final NativePad nativePad=new NativePad(this,deck);
    private RefreshedPause menu;
    private boolean stick,tapDown;
    private long downTime;
    private float ax,ay;
    private final Set<Integer> held=new HashSet<>();
    private long preloadSince;
    private final Banks.RecoveringSounds sounds=new Banks.RecoveringSounds();
    private int previousFrame=-1,previousState=-1;
    private long sampleStart;
    private int sampleCount;
    private void sampleTiming(){
        if(app.run==null||app.appRunningState!=3||app.run.bPaused){sampleStart=0;return;}
        long now=SystemClock.uptimeMillis();
        if(sampleStart==0||previousFrame!=app.currentFrame){
            sampleStart=now;sampleCount=app.run.rhLoopCount;
        }else if(now-sampleStart>=5000){
            Log.i(TAG,"frame="+app.currentFrame+" ticks="+(app.run.rhLoopCount-sampleCount)+
                " elapsedMs="+(now-sampleStart)+" target="+app.gaFrameRate+" viewport="+viewportWidth+"x"+viewportHeight);
            sampleCount=app.run.rhLoopCount;sampleStart=now;
        }
    }
    private void checkPreload(){
        sounds.install(app);
        // Refreshed 1.6.1 can still be waiting on SoundPool after it has reported
        // failed requests. Never advance the game or change the sound bank.
        int state=app.appRunningState;
        if(app.frame!=null && app.run!=null && (state==3||state==7)){
            OpenGL.WorldView.install(app);
            if(app.frame.leWidth<854)app.frame.leWidth=854;
            if(app.widthSetting!=854 || previousFrame!=app.currentFrame || previousState!=state){
                app.widthSetting=854;
                updateViewport();
                Log.i(TAG,"camera "+app.gaCxWin+" viewport "+viewportWidth+"x"+viewportHeight);
            }
        }
        if(previousState!=state || previousFrame!=app.currentFrame){
            previousState=state;previousFrame=app.currentFrame;preloadSince=0;
            Log.i(TAG,"frame "+previousFrame+" state "+state);
        }
        if(state!=7 || Application.CRunApp.allSoundsPreLoaded || menu.isOpen()){
            preloadSince=0;return;
        }
        long now=SystemClock.uptimeMillis();
        if(preloadSince==0)preloadSince=now;
        if(now-preloadSince>=6000){
            Log.w(TAG,"Sound preload timed out on frame "+previousFrame);
            Application.CRunApp.allSoundsPreLoaded=true;
            preloadSince=0;
        }
    }
    private final Runnable poll=new Runnable(){
        public void run(){
            if(!running)return;
            if(app!=null){sampleTiming();checkPreload();}
            if(aim!=null)aim.tick();
            if(!blocked && lower!=null && app!=null)try{update();}catch(RuntimeException ex){Log.e(TAG,"frame",ex);blocked=true;restore();}
            getWindow().getDecorView().postOnAnimation(this);
        }
    };
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);displays=getSystemService(DisplayManager.class);
        aim=new TouchPointer(this);
        PadProfiles.bind(this,"fnaf-world");
        PauseArt.prepare(this);
        menu=new RefreshedPause(this,this::unpause);
    }
    @Override protected void onResume(){
        super.onResume();
        WindowManager.LayoutParams params=getWindow().getAttributes();
        for(Display.Mode mode:getDisplay().getSupportedModes()){
            if(Math.max(mode.getPhysicalWidth(),mode.getPhysicalHeight())==1920 &&
               Math.min(mode.getPhysicalWidth(),mode.getPhysicalHeight())==1080 &&
               Math.abs(mode.getRefreshRate()-60)<.2f){
                params.preferredDisplayModeId=mode.getModeId();
                params.preferredRefreshRate=60f;
                getWindow().setAttributes(params);break;
            }
        }
        sampleStart=0;
        running=true;blocked=false;preloadSince=0;
        displays.registerDisplayListener(this,null);attach();
        getWindow().getDecorView().postOnAnimation(poll);
    }
    @Override protected void onPause(){
        running=false;stopStick();held.clear();if(menu.isOpen())menu.close();getWindow().getDecorView().removeCallbacks(poll);
        displays.unregisterDisplayListener(this);detach();super.onPause();
    }
    public void onDisplayAdded(int id){attach();}
    public void onDisplayRemoved(int id){attach();}
    public void onDisplayChanged(int id){attach();}
    void attach(){
        if(!running)return;
        Display d=single?null:WiiDsDisplays.companion(this,displays);
        if(companion!=null&&d!=null&&d.isValid()&&d.getDisplayId()==companion.getDisplay().getDisplayId())return;
        detach();if(d==null)return;
        Presentation p=new Presentation(this,d,android.R.style.Theme_Material_NoActionBar_Fullscreen);
        p.getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        p.getWindow().setDecorFitsSystemWindows(false);
        root=new FrameLayout(p.getContext());lower=new LiveDisplay(p.getContext(),this);
        root.addView(lower,new FrameLayout.LayoutParams(-1,-1));p.setContentView(root);
        p.setOnDismissListener(dialog->{if(companion==p)detach();});
        companion=p;
        try{p.show();p.getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());}
        catch(WindowManager.InvalidDisplayException|WindowManager.BadTokenException|SecurityException gone){detach();}
    }
    void detach(){
        if(menu!=null&&menu.isOpen())menu.attach(findViewById(android.R.id.content),true);
        restore();Presentation p=companion;companion=null;lower=null;root=null;
        if(p!=null)p.dismiss();
    }
    void clearControls(){
        nativePad.clear();stopStick();held.clear();direction=0;
        if(tapDown){tapDown=false;pointer(MotionEvent.ACTION_CANCEL,0,0);}
        deck.cancel();
    }
    private View fieldTransition;
    private void transition(boolean dark){
        if(dark && fieldTransition==null){
            fieldTransition=new View(this);
            fieldTransition.setBackgroundColor(0xff000000);
            addContentView(fieldTransition,new FrameLayout.LayoutParams(-1,-1));
        }
        if(fieldTransition!=null)fieldTransition.setVisibility(dark?View.VISIBLE:View.GONE);
    }
    void restore(){transition(false);if(aim!=null)aim.stop();clearControls();deck.restore();}
    void update(){
        if(menu.isOpen())return;
        // The first field tick creates the unlocked jump sprites after the
        // preload pass. Reveal both panels after their first layout commits.
        transition(app.currentFrame==5 && (app.appRunningState==1 || app.appRunningState==7 ||
            (app.appRunningState==3 && app.run!=null && app.run.rhLoopCount<3)));
        deck.draw(lower,app.run);
    }
    boolean aiming(){return aim!=null&&aim.active();}
    void drawPointer(LiveDisplay s){aim.surface(s);}
    boolean lowerTouch(MotionEvent event){
        if(menu.isOpen()||lower==null||!running)return false;
        if(aiming())return aim.touch(event,lower.w,lower.h);
        if(event.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN&&event.getPointerCount()==2){
            aim.toggle();return true;
        }
        return deck.touch(event);
    }
    int touchWidth(){return app==null?800:854-2*OpenGL.WorldView.inset(app.currentFrame);}
    void sendNative(MotionEvent event){super.dispatchTouchEvent(event);}
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        if(app==null||app.run==null||menu==null||menu.isOpen()||scaleX<=0)return super.dispatchTouchEvent(event);
        MotionEvent copy=MotionEvent.obtain(event);
        float dx=OpenGL.WorldView.inset(app.currentFrame);
        if(deck.split()&&(event.getY()-viewportY)/scaleY>=368&&(event.getX()-viewportX)/scaleX>407)dx=266;
        copy.offsetLocation(-dx*scaleX,0);
        try{return super.dispatchTouchEvent(copy);}finally{copy.recycle();}
    }
    void mirrorTouch(MotionEvent event,float width,float height){
        MotionEvent copy=MotionEvent.obtain(event);
        android.graphics.Matrix transform=new android.graphics.Matrix();
        transform.setScale(touchWidth()*scaleX/width,480*scaleY/height);
        transform.postTranslate(viewportX,viewportY);
        copy.transform(transform);copy.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        downTime=event.getDownTime();
        try{sendNative(copy);}finally{copy.recycle();}
    }
    void cancelNativeTouch(){pointer(MotionEvent.ACTION_CANCEL,0,0);}
    void pointer(int type,float x,float y){
        long now=SystemClock.uptimeMillis();
        if(type==0)downTime=now;
        MotionEvent e=MotionEvent.obtain(downTime,now,type,viewportX+x*scaleX,viewportY+y*scaleY,0);
        e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        try{sendNative(e);}finally{e.recycle();}
    }
    void tap(int x,int y){
        if(tapDown)return;
        stopStick();tapDown=true;pointer(0,x,y);
        final long gesture=downTime;
        getWindow().getDecorView().postDelayed(()->{
            if(tapDown&&downTime==gesture){pointer(1,x,y);tapDown=false;}
        },85);
    }
    void stopStick(){
        if(stick){pointer(1,ax,ay);stick=false;}
    }
    void steer(float x,float y){
        if(tapDown||!deck.field())return;
        double mag=Math.hypot(x,y);
        if(mag<.28){stopStick();return;}
        CObject pad=deck.control("mobile touchpad"); if(pad==null){stopStick();return;}
        ax=deck.x(pad);ay=deck.y(pad); if(Math.abs(x)>Math.abs(y))ax+=Math.signum(x)*64;else ay+=Math.signum(y)*64; if(!stick){pointer(0,ax,ay);stick=true;}
        pointer(2,ax,ay);
    }
    private void pause(){
        if(menu.isOpen()||app==null||app.run==null||app.run.bPaused)return;
        aim.stop();clearControls();app.run.pause();
        menu.attach(root==null?findViewById(android.R.id.content):root,root==null);
        home(0);
    }
    private void unpause(){
        menu.detach();held.clear();
        if(app!=null&&app.run!=null)app.run.resume();
    }
    private void home(int i){
        menu.show(new Page("Paused").focus(i).back(menu::close)
            .key("Resume","",menu::close)
            .key("Options","",this::options)
            .key("Controls","",this::controls)
            .key("Quit Game","",this::quit));
    }
    private void options(){
        AudioManager audio=getSystemService(AudioManager.class);
        int stream=AudioManager.STREAM_MUSIC;
        Runnable back=()->home(1);
        Page page=new Page("Options").back(back)
            .row("Volume",()->Math.round(100f*audio.getStreamVolume(stream)/Math.max(1,audio.getStreamMaxVolume(stream)))+"%",
                step->audio.adjustStreamVolume(stream,step>0?AudioManager.ADJUST_RAISE:AudioManager.ADJUST_LOWER,0))
            .key(single?"Use Both Screens":"Use Top Only","",()->{
                menu.close();single=!single;blocked=false;attach();
            });
        if(!single)page.key("Zoom Map","",()->{deck.zoom();menu.close();});
        menu.show(page.key("Save Files","",()->menu.show(new Page("Save Files").back(this::options)
            .note("Refreshed keeps four save files here. Use Save on the world map to keep your progress. Your files in the original app are separate.")
            .key("Back","",this::options))).key("Back","",back));
    }
    private void controls(){
        Runnable back=()->home(2);
        menu.show(new Page("Controls").back(back)
            .note("Move with the stick or drag the map. A selects, X finishes a grid or zooms the map. Y opens Party, L opens Chips and R opens Bytes.\n\nPress R3 or tap below with two fingers to aim. Hold A to drag. B exits.")
            .key("Pointer","",()->{menu.close();aim.toggle();})
            .key("Button Layout","",()->PadProfiles.open(this,"fnaf-world",menu,this::controls))
            .key("Back","",back));
    }
    private void quit(){
        Runnable stay=()->home(3);
        menu.show(new Page("Quit Game?").back(stay)
            .note("Any progress since your last save will be lost.")
            .key("Cancel","",stay).key("Quit Game","",this::finish));
    }
    @Override public boolean dispatchKeyEvent(KeyEvent raw){
        if(menu==null)return super.dispatchKeyEvent(raw);
        KeyEvent e=PadProfiles.key(this,raw);int k=e.getKeyCode();
        if(menu.isOpen())return menu.key(e)||super.dispatchKeyEvent(e);
        if(k==4||k==108||k==109){
            if(e.getAction()==0&&e.getRepeatCount()==0)pause();return true;
        }
        if(aim.key(e))return true;
        if(nativePad.key(e))return true;
        if(k>=19&&k<=22&&deck.field()){
            if(e.getAction()==0)held.add(k);else held.remove(k);
            steer((held.contains(22)?1:0)-(held.contains(21)?1:0),(held.contains(20)?1:0)-(held.contains(19)?1:0));
            return true;
        }
        if(lower!=null&&((k>=19&&k<=22)||k==96||k==97||k==99||k==100||k==102||k==103||k==66)){
            if(e.getAction()==KeyEvent.ACTION_UP&&(k==96||k==66))deck.releasePartyButton(e.isCanceled());
            if(e.getAction()==0&&e.getRepeatCount()==0)deck.pad(k);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
    private int direction;
    @Override public boolean dispatchGenericMotionEvent(MotionEvent raw){
        if(menu==null||!raw.isFromSource(InputDevice.SOURCE_JOYSTICK))return super.dispatchGenericMotionEvent(raw);
        MotionEvent e=PadProfiles.motion(this,raw);
        try{
            if(menu.isOpen())return menu.stick(e);
            if(aim.axes(e))return true;
            float x=e.getX()+e.getAxisValue(MotionEvent.AXIS_HAT_X),y=e.getY()+e.getAxisValue(MotionEvent.AXIS_HAT_Y);
            if(nativePad.move(x,y))return true;
            if(deck.field())steer(x,y);
            else {
                int k=Math.hypot(x,y)<.55?0:Math.abs(y)>Math.abs(x)?(y<0?19:20):(x<0?21:22);
                if(k!=0&&k!=direction)deck.pad(k);
                direction=k;
            }
            return true;
        }finally{if(e!=raw)e.recycle();}
    }
}
