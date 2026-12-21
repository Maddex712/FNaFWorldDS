package com.refreshed.androidport;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import java.util.*;
import java.util.function.*;
import static android.view.KeyEvent.*;

/** Refreshed's own pause presentation. Layout and input use the same local bounds. */
public final class RefreshedPause extends View {
    static final class Choice {
        final RectF box=new RectF();
        final String label;
        final Supplier<String> value;
        final IntConsumer change;
        final Runnable tap;
        Choice(String l,Supplier<String> v,IntConsumer c,Runnable action){
            label=l;value=v;change=c;tap=action;
        }
    }
    public static final class Page {
        final String title;
        final ArrayList<Choice> rows=new ArrayList<>();
        Runnable up;
        String info="";
        int index;
        public Page(String title){this.title=title;}
        public Page key(String label,String unused,Runnable tap){rows.add(new Choice(label,null,null,tap));return this;}
        public Page row(String label,Supplier<String> value,IntConsumer change){rows.add(new Choice(label,value,change,null));return this;}
        public Page note(String text){info=text;return this;}
        public Page back(Runnable action){up=action;return this;}
        public Page focus(int n){index=n;return this;}
    }
    private final Runnable dismissed;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint type=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    private final Rect src=new Rect();
    private final RectF dst=new RectF(),paper=new RectF();
    private final ArrayList<String> lines=new ArrayList<>();
    private Page page;
    private int stickDir,held=-1;
    private float fontSize;
    private boolean dirty;
    private long since;
    RefreshedPause(Context context,Runnable callback){
        super(context);dismissed=callback;
        type.setTypeface(PauseArt.face(context));type.setStrokeJoin(Paint.Join.ROUND);
        type.setTextAlign(Paint.Align.CENTER);setClickable(true);
    }
    boolean isOpen(){return page!=null;}
    void attach(ViewGroup parent,boolean top){
        if(getParent()==parent)return;
        detach();
        parent.addView(this,new ViewGroup.LayoutParams(-1,-1));
        bringToFront();
    }
    void detach(){
        if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);
        held=-1;stickDir=0;
    }
    void close(){
        if(page==null)return;
        page=null;held=-1;dismissed.run();
    }
    public void refresh(){dirty=true;invalidate();}
    public void show(Page p){
        if(page==null)since=SystemClock.uptimeMillis();
        page=p;
        page.index=Math.max(0,Math.min(page.rows.size()-1,page.index));
        held=-1;refresh();
    }
    private boolean home(){return page.title.equals("Paused");}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){dirty=true;}
    private void layoutPage(float w,float h){
        int count=page.rows.size();
        float unit=Math.min(w,h);
        if(home()){
            float width=Math.min(w*.444f,unit*.665f);
            for(int i=0;i<count;i++){
                float cx=w*(w/h>1.46f?.292f:.258f),cy=h*(.328f+i*.171f);
                page.rows.get(i).box.set(cx-width/2,cy-h*.070f,cx+width/2,cy+h*.070f);
            }
        }else{
            float bw=Math.min(w*.83f,h*.997f);
            float top=.206f*h;
            if(!page.info.isEmpty()){
                float maxH=Math.min(h*.42f,h*(.738f-.081f*count));
                fontSize=.046f*unit;
                do{
                    lines.clear();type.setTextSize(fontSize);type.setFakeBoldText(false);
                    for(String part:page.info.split("\\n")){
                        if(part.isEmpty())lines.add("");
                        while(!part.isEmpty()){
                            int end=type.breakText(part,true,bw*.94f,null);
                            if(end<part.length()){
                                int space=part.lastIndexOf(' ',end);
                                if(space>0)end=space;
                            }
                            end=Math.max(1,end);
                            lines.add(part.substring(0,end));part=part.substring(end).trim();
                        }
                    }
                    if(lines.size()*fontSize*1.12f<=maxH||fontSize<unit*.022f)break;
                    fontSize*=.94f;
                }while(true);
                float ph=lines.size()*fontSize*1.12f+unit*.055f;
                paper.set((w-bw)/2,top,(w+bw)/2,top+ph);
                top+=ph+.026f*h;
            }
            float step=Math.min(h*.174f,(h*.966f-top)/count);
            top+=(h*.966f-top-step*count)*.36f;
            for(int i=0;i<count;i++){
                Choice row=page.rows.get(i);
                float width=row.value==null?Math.min(bw,unit*.69f):bw;
                float cy=top+(i+.5f)*step;
                row.box.set((w-width)/2,cy-.431f*step,(w+width)/2,cy+.431f*step);
            }
        }
        dirty=false;
    }
    private void sprite(Canvas c,Bitmap b,float x,float y,float width){
        dst.set(x,y,x+width,y+width*b.getHeight()/b.getWidth());
        c.drawBitmap(b,null,dst,ink);
    }
    private void scene(Canvas c,float w,float h,float t,PauseArt a){
        c.drawColor(0xff67b9ff);
        if(a==null)return;
        float drift=(float)Math.sin(t*.35f);
        float sw=Math.max(w*1.12f,h);
        sprite(c,a.sky,(w-sw)*.5f+drift*w*.033f,-sw*.47f,sw);
        float width=Math.max(h*1.65f,w*1.04f);
        float x=(w-width)*.5f;
        sprite(c,a.trees,x,h*.176f,width);
        sprite(c,a.grass,x,h*.01f,width);
        if(home()){
            int frame=(int)(t*10)%22;
            Bitmap freddy=a.wave[Math.min(frame,22-frame)];
            // In the 600px source Freddy reaches from x=168 to x=513.
            // Keep his hand inside the screen and anchor the portrait at the waist.
            float fw=Math.min(h*1.26f,w*.854f);
            float offset=Math.min(w*.735f-fw*.5f,w*.978f-fw*.855f);
            float ground=h*1.018f;
            sprite(c,freddy,offset,ground-fw*2/3,fw);
        }else c.drawColor(0x6900113b);
        for(int i=0;i<9;i++){
            float phase=(float)Math.sin(2.8f*t+i*1.4f);
            float side=h*(.012f+.024f*(phase+1)/2);
            float x0=w*(.06f+.11f*i),y0=h*(.063f+.045f*(i*7%4));
            ink.setAlpha((int)(127+phase*123));
            sprite(c,a.spark,x0-side/2,y0-side/2,side);
        }
        ink.setAlpha(255);
    }
    private float fit(String text,float size,float maxWidth){
        type.setTextSize(size);
        float scale=Math.min(1,maxWidth/Math.max(1,type.measureText(text)));
        type.setTextSize(size*scale);return size*scale;
    }
    private void title(Canvas c,float w,float h){
        String s=page.title.toUpperCase(Locale.ROOT);
        type.setFakeBoldText(true);type.setTextSkewX(-.13f);
        float size=fit(s,h*(home()?.168f:.122f),w*(home()?.683f:.85f));
        float x=w*.488f,y=h*(home()?.123f:.101f)-(type.ascent()+type.descent())/2;
        type.setStyle(Paint.Style.STROKE);
        type.setStrokeWidth(size*.163f);type.setColor(0xff241332);
        c.drawText(s,x-size*.01f,y+size*.04f,type);
        type.setStrokeWidth(size*.103f);type.setColor(0xff9e2289);c.drawText(s,x,y,type);
        type.setStrokeWidth(size*.047f);type.setColor(0xffff76ca);c.drawText(s,x,y,type);
        type.setStyle(Paint.Style.FILL);type.setColor(Color.WHITE);c.drawText(s,x,y,type);
        type.setTextSkewX(0);
    }
    private void slice(Canvas c,Bitmap b,int start,int end,float left,float right,RectF box){
        src.set(start,0,end,b.getHeight());dst.set(left,box.top,right,box.bottom);
        c.drawBitmap(b,src,dst,ink);
    }
    private void row(Canvas c,Choice row,boolean selected,boolean pressed,PauseArt art){
        RectF r=row.box;
        float x=r.centerX(),y=r.centerY(),h=r.height(),w=r.width();
        c.save();
        if(pressed)c.scale(.955f,.955f,x,y);
        if(art!=null){
            // Take the original curved ends and an unlettered strip of the
            // game's slot graphic so all button captions remain legible.
            Bitmap b=selected?art.gold:art.blue;
            float cap=Math.min(w*.22f,h*42/82);
            float l=Math.round(r.left+cap),end=Math.round(r.right-cap);
            slice(c,b,0,42,r.left,l,r);
            slice(c,b,42,200,l,end,r);
            slice(c,b,200,242,end,r.right,r);
        }else{
            ink.setColor(selected?0xffffdb38:0xff3258a8);c.drawRoundRect(r,h*.22f,h*.22f,ink);
            ink.setColor(Color.WHITE);
        }
        type.setFakeBoldText(true);type.setTextAlign(Paint.Align.CENTER);
        String label=row.label;
        if(row.value!=null)label+="    "+row.value.get();
        float size=fit(label,h*(home()?.595f:.54f),w*(row.change==null?.85f:.72f));
        float baseline=y-(type.ascent()+type.descent())/2-h*.032f;
        type.setStyle(Paint.Style.STROKE);type.setStrokeWidth(size*.092f);
        type.setColor(0xff132447);c.drawText(label,x,baseline+size*.032f,type);
        type.setStyle(Paint.Style.FILL);type.setColor(Color.WHITE);c.drawText(label,x,baseline,type);
        if(row.change!=null){
            type.setTextSize(h*.63f);type.setColor(selected?0xff213369:Color.WHITE);
            c.drawText("<",r.left+w*.081f,y+h*.165f,type);
            c.drawText(">",r.right-w*.081f,y+h*.165f,type);
        }
        c.restore();
    }
    @Override protected void onDraw(Canvas c){
        if(page==null)return;
        float w=getWidth(),h=getHeight();
        if(w<=0||h<=0)return;
        if(dirty)layoutPage(w,h);
        PauseArt a=PauseArt.current();
        scene(c,w,h,(SystemClock.uptimeMillis()-since)/1000f,a);
        title(c,w,h);
        if(!page.info.isEmpty()){
            float rad=h*.03f;
            ink.setColor(0xe91b315c);c.drawRoundRect(paper,rad,rad,ink);
            ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(h*.004f);
            ink.setColor(Color.WHITE);c.drawRoundRect(paper,rad,rad,ink);ink.setStyle(Paint.Style.FILL);
            type.setTextSize(fontSize);type.setFakeBoldText(false);
            type.setTextAlign(Paint.Align.LEFT);type.setColor(Color.WHITE);
            float y=paper.centerY()-(lines.size()-1)*fontSize*.56f-(type.ascent()+type.descent())/2;
            for(String line:lines){c.drawText(line,paper.left+paper.width()*.03f,y,type);y+=fontSize*1.12f;}
            type.setTextAlign(Paint.Align.CENTER);
        }
        for(int i=0;i<page.rows.size();i++)row(c,page.rows.get(i),page.index==i,held==i,a);
        postInvalidateDelayed(33);
    }
    private int hit(float x,float y){
        for(int i=0;i<page.rows.size();i++)if(page.rows.get(i).box.contains(x,y))return i;
        return -1;
    }
    private void activate(int step){
        Choice item=page.rows.get(page.index);
        if(item.change!=null){item.change.accept(step);invalidate();}
        else if(item.tap!=null)item.tap.run();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(page==null)return true;
        int at=hit(e.getX(),e.getY());
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                held=at;if(at>=0)page.index=at;break;
            case MotionEvent.ACTION_MOVE:if(at!=held)held=-1;break;
            case MotionEvent.ACTION_POINTER_DOWN:case MotionEvent.ACTION_CANCEL:held=-1;break;
            case MotionEvent.ACTION_UP:
                boolean execute=at!=-1&&held==at;
                held=-1;
                if(execute)activate(e.getX()<page.rows.get(at).box.centerX()?-1:1);
                break;
        }
        invalidate();return true;
    }
    private void navigate(int code){
        held=-1;
        Choice item=page.rows.get(page.index);
        int step=code==KEYCODE_DPAD_LEFT||code==KEYCODE_DPAD_UP?-1:1;
        if(item.change!=null&&(code==KEYCODE_DPAD_LEFT||code==KEYCODE_DPAD_RIGHT))activate(step);
        else page.index=Math.floorMod(page.index+step,page.rows.size());
        invalidate();
    }
    boolean key(KeyEvent e){
        int code=e.getKeyCode();
        if(code==KEYCODE_VOLUME_UP||code==KEYCODE_VOLUME_DOWN||code==KEYCODE_VOLUME_MUTE)return false;
        if(e.getAction()!=KeyEvent.ACTION_DOWN||e.getRepeatCount()!=0)return true;
        switch(code){
            case KEYCODE_BACK:case KEYCODE_BUTTON_B:case KEYCODE_ESCAPE:
                if(page.up==null)close();else page.up.run();break;
            case KEYCODE_BUTTON_START:case KEYCODE_BUTTON_SELECT:close();break;
            case KEYCODE_BUTTON_A:case KEYCODE_ENTER:case KEYCODE_DPAD_CENTER:activate(1);break;
            case KEYCODE_DPAD_LEFT:case KEYCODE_DPAD_RIGHT:
            case KEYCODE_DPAD_UP:case KEYCODE_DPAD_DOWN:navigate(code);break;
        }
        return true;
    }
    boolean stick(MotionEvent e){
        float x=e.getX()+e.getAxisValue(MotionEvent.AXIS_HAT_X);
        float y=e.getY()+e.getAxisValue(MotionEvent.AXIS_HAT_Y);
        int code=Math.max(Math.abs(x),Math.abs(y))<.55?0:
            Math.abs(x)>Math.abs(y)?(x<0?21:22):(y<0?19:20);
        if(code!=0&&code!=stickDir)navigate(code);
        stickDir=code;return true;
    }
}
