package com.refreshed.androidport;

import Objects.CObject;
import Objects.CText;
import Runtime.SurfaceView;
import Sprites.CSprite;
import Banks.CImage;
import RunLoop.CRun;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.*;
import java.util.*;

/** Draw the game's own live controls. Never change the object's input visibility. */
final class GameDeck {
    private final DualActivity host;
    private CRun run;
    private LiveDisplay screen;
    private final HashMap<String,CObject> byName=new HashMap<>();
    private final ArrayList<CObject> buttons=new ArrayList<>(), moves=new ArrayList<>();
    private final ArrayList<CObject> grid=new ArrayList<>(),summaries=new ArrayList<>();
    private final ArrayList<CObject> jumps=new ArrayList<>();
    private final Map<CSprite,CObject> hidden=new IdentityHashMap<>(), next=new IdentityHashMap<>();
    private final ArrayList<Target> targets=new ArrayList<>();
    private CObject pressed,selected,inspecting;
    private int active=-1;
    private int moveIndex;
    private boolean overview,field,tapMap,dragMap,interactive,partyLive;
    private float w,h;
    private final FieldLayout map=new FieldLayout();
    private final PartyLayout roster=new PartyLayout();
    private final PartySwap swap=new PartySwap();
    private int padSlot=-1;
    private final CObject[] teamMembers=new CObject[8];
    private final ArrayList<CObject> candidates=new ArrayList<>();
    boolean split(){return partyLive&&scene==4;}
    private int scene;
    private long pressTime;
    private float px,py;
    private static final int HIDDEN=128;
    private static final String[] HUD={"party","chips","chips 2","save"};
    static final class Target {
        final CObject object;final RectF rect;final short id;
        Target(CObject o,float x,float y,float w,float h){object=o;id=o.hoCreationId;rect=new RectF(x,y,x+w,y+h);}
        boolean alive(){return id==object.hoCreationId&&object.roc!=null;}
    }
    GameDeck(DualActivity a){host=a;}
    static String name(CObject o){return o==null||o.hoOiList==null||o.hoOiList.oilName==null?"":o.hoOiList.oilName.toLowerCase(Locale.ROOT);}
    static boolean visible(CObject o){return o!=null && (o.hoFlags&1)==0 && (o.ros==null || (o.ros.rsFlags&1)==0);}
    int x(CObject o){return o.hoX-run.rhWindowX-o.hoImgXSpot+o.hoImgWidth/2;}
    int y(CObject o){return o.hoY-run.rhWindowY-o.hoImgYSpot+o.hoImgHeight/2;}
    boolean ready(){return interactive&&host.app!=null&&host.app.run==run&&scene==host.app.currentFrame;}
    CObject control(String name){CObject o=obj(name);return on(o)?o:null;}
    private boolean on(CObject o){return visible(o)&&x(o)>0&&x(o)<host.app.gaCxWin&&y(o)>0&&y(o)<480;}
    private CObject obj(String key){return byName.get(key);}
    private int tex(CObject o){
        if(o==null||o.roc==null||o.roc.rcImage<0)return 0;
        CImage im=host.app.imageBank.getImageFromHandle(o.roc.rcImage);
        return im==null?0:im.texture();
    }
    void restore(){
        padSlot=-1;
        swap.cancel();
        partyLive=false;
        host.partyIntro(false);
        OpenGL.WorldView.split(false,false);
        host.nativePad.clear();
        hidden.forEach(this::release);
        host.cursor(null);
        hidden.clear();next.clear();targets.clear();selected=pressed=null;interactive=dragMap=field=tapMap=false;active=-1;
    }
    void cancel(){
        padSlot=-1;
        swap.cancel();
        host.nativePad.clear();
        if(dragMap)host.stopStick();
        inspecting=pressed=selected=null;dragMap=tapMap=false;host.cursor(null);
    }
    private void take(CObject o){
        if(o==null||o.roc==null||o.roc.rcSprite==null)return;
        CSprite sprite=o.roc.rcSprite;
        if(hidden.containsKey(sprite)||(sprite.sprFlags&HIDDEN)==0)next.put(sprite,o);
    }
    private void release(CSprite s,CObject o){
        // The game itself hides field controls on entry to a fight or conversation.
        if(visible(o)&&o.roc!=null&&o.roc.rcSprite==s)s.sprFlags&=~HIDDEN;
    }
    private void commit(){
        hidden.forEach((s,o)->{if(!next.containsKey(s))release(s,o);});
        hidden.clear();
        next.forEach((s,o)->{s.sprFlags|=HIDDEN;hidden.put(s,o);});
        next.clear();
        boolean intro=partyLive&&!on(obj("char"));
        host.partyIntro(intro&&interactive);
        OpenGL.WorldView.split(partyLive,intro);
        boolean focus=!partyLive&&grid.contains(selected);
        if(!partyLive||intro||!summaries.contains(inspecting))inspecting=null;
        host.cursor(interactive?(focus?selected:inspecting):null);
    }
    private int alpha(CObject o){
        return o==null||o.ros==null?255:o.ros.rsEffectParam>>>24;
    }
    private void bg(String key){
        CObject o=obj(key);
        if(o==null||o.hoImgWidth<=0||o.hoImgHeight<=0)return;
        float iw=o.hoImgWidth,ih=o.hoImgHeight;
        float scale=Math.max(w/iw,h/ih);
        screen.image(tex(o),(w-iw*scale)/2,(h-ih*scale)/2,iw*scale,ih*scale,0,0,1,1);
    }
    private void landscape(){
        CObject sky=obj("sky");
        if(sky==null)return;
        float f=scene==2?Math.max(0,Math.min(1,(run.rhWindowY-350)/370f)):1;
        float sw=Math.min(.66f*w/h,1f),sh=sw*h/w; screen.image(tex(sky),0,0,w,h,.5f-sw/2,.08f+.26f*f,sw,sh);
        if(f>0){
            float scale=Math.max(w/800,h/480);
            float offset=h*(1-f);
            String grass=scene==2?"grass bg":"bg land";
            String trees=scene==2?"background grass":"bg back trees";
            screen.image(tex(obj(trees)),(w-800*scale)/2,offset+h*.045f,800*scale,217*scale,0,0,1,1);
            screen.image(tex(obj(grass)),(w-800*scale)/2,offset+h-480*scale,800*scale,480*scale,0,0,1,1);
        }
    }
    private void button(String key,float x,float y,float width,float height){
        button(obj(key),w*x,h*y,w*width,h*height);
    }
    private void button(CObject o,float cx,float cy,float maxW,float maxH){
        if(!on(o)||o.hoImgWidth<1||o.hoImgHeight<1)return;
        float scale=Math.min(maxW/o.hoImgWidth,maxH/o.hoImgHeight);
        float bw=o.hoImgWidth*scale,bh=o.hoImgHeight*scale;
        float x=cx-bw*.5f,y=cy-bh*.5f;
        if(o==selected||o==pressed){
            float edge=Math.max(3,h*.006f);
            screen.rect(x-edge,y-edge,bw+2*edge,bh+2*edge,0xffffd65b);
        }
        int opacity=alpha(o);
        screen.brightness=opacity<200?.52f:1;
        if(screen.image(tex(o),x,y,bw,bh,0,0,1,1)){
            if(opacity>=200)targets.add(new Target(o,x,y,bw,bh));
            take(o);
        }
        screen.brightness=1;
    }
    private void title(){
        landscape();
        buttons.sort(Comparator.comparingInt(this::x));
        if(buttons.size()!=4)return;
        for(int i=0;i<4;i++){
            CObject b=buttons.get(i);
            if(alpha(b)<240)continue;
            button(b,w*.5f,h*(.245f+i*.176f),w*.65f,h*.148f);
        }
    }
    private void files(){
        landscape();
        if(on(obj("btt confirm"))){
            button("btt cancel",.26f,.58f,.43f,.17f);
            button("btt confirm",.74f,.58f,.43f,.17f);
        }else if(on(obj("btt slot 1"))){
            for(int i=0;i<4;i++)button("btt slot "+(i+1),.264f+.472f*(i%2),.28f+.201f*(i/2),.44f,.18f);
            take(obj("win save files"));
            button("btt continue",.74f,.689f,.436f,.144f);
            button("btt new game",.26f,.689f,.436f,.144f);
            button("btt return main",.133f,.884f,.221f,.124f);
            button("btt badges",.378f,.884f,.221f,.124f);
            button("btt clone",.622f,.884f,.221f,.124f);
            button("btt clear",.867f,.884f,.221f,.124f);
        }else if(on(obj("btt create"))){
            String[] modes={"fixed","adventure","nuzlocke","easy","normal","hard"};
            for(int i=0;i<6;i++)button("btt "+modes[i],.264f+.472f*(i/3),.18f+.186f*(i%3),.437f,.168f);
            take(obj("win game type"));take(obj("win difficulty"));
            button("btt create",.51f,.763f,.46f,.16f);
            button("btt return creation",.5f,.912f,.32f,.105f);
            button("btt modifier settings",.845f,.8f,.15f,.178f);
        }else{
            button("btt return modifiers",.5f,.86f,.47f,.155f);
            button("btt return badges",.5f,.86f,.47f,.155f);
        }
    }
    private void caption(String key,float left,float cy,float width,float height){
        CObject label=obj(key);
        if(!(label instanceof CText)||!on(label))return;
        CImage image=OpenGL.LabelImage.get((CText)label);
        if(image==null)return;
        float k=Math.min(width/image.getWidth(),height/image.getHeight());
        // Keep these strings drawing in Fusion so it refreshes their textures.
        screen.image(image.texture(),left,cy-k*image.getHeight()/2,k*image.getWidth(),k*image.getHeight(),0,0,1,1);
    }
    private void party(){
        bg("spr background");
        if(!on(obj("page string"))||!on(obj("bg 2")))return;
        for(CObject o:grid)if(!screen.valid(tex(o)))return;
        partyLive=true;
        Arrays.fill(teamMembers,null);
        candidates.clear();
        for(CObject o:grid){
            if(y(o)<280)candidates.add(o);
            else{
                int index=Math.round((x(o)-95)/62f);
                if(index>=0&&index<8)teamMembers[index]=o;
            }
        }
        if(swap.active()&&(!swap.unchanged()||swap.from>=0&&teamMembers[swap.from]==null))cancel();
        candidates.sort(Comparator.comparingInt(o->y(o)*1000+x(o)));
        roster.place(w,h,candidates.size());
        screen.rect(0,0,w,h,0x54101d45);
        screen.rect(0,0,w,h*.122f,0xde09143c);
        screen.rect(0,h*.12f,w,h*.003f,0xffcedbf5);
        caption("page game name",w*.145f,h*.061f,w*.535f,h*.08f);
        caption("page string",w*.69f,h*.061f,w*.174f,h*.08f);
        button("up scroll",.069f,.061f,.103f,.102f);
        button("up scroll 2",.931f,.061f,.103f,.102f);
        float team=roster.y(0,true),side=roster.size(true),cell=side/.94f;
        for(int i=0;i<8;i++){
            float cx=roster.x(i,true);
            screen.rect(cx-cell/2,team-cell/2,cell,cell,i<4?0xff66bbff:0xffff84bc);
            screen.rect(cx-side/2,team-side/2,side,side,0xff101837);
        }
        // Character slots, team members and numbered badges are separate
        // live sprites. Recalculate from the game on each scroll and swap.
        for(CObject o:grid)portrait(o,false);
        for(CObject o:moves)portrait(o,true);
        screen.rect(0,h*.774f,w,h*.226f,0xd209143c);
        screen.rect(0,h*.774f,w,h*.003f,0xffcedbf5);
        button("show icon 2",.18f,.833f,.286f,.085f);
        button("show icon",.18f,.938f,.286f,.085f);
        button("active 3",.466f,.887f,.242f,.105f);
        button("active 2",.794f,.887f,.366f,.169f);
        if(swap.dragging)drawSwap(side);
    }
    private void drawSwap(float d){
        float y=roster.y(0,true)-d/2;
        float edge=d*.045f;
        int nextEmpty=swap.nextEmpty();
        if(nextEmpty>=0&&nextEmpty!=swap.over){
            screen.rect(roster.x(nextEmpty,true)-d/2,y,d,d,0x55ffe47c);
        }
        if(swap.from>=0){
            float source=roster.x(swap.from,true)-d/2;
            screen.rect(source,y,d,d,0xb2071032);
            if(swap.over>=0&&teamMembers[swap.over]!=null){
                // Show the return trip only when two teammates exchange slots.
                screen.brightness=.78f;
                screen.image(tex(teamMembers[swap.over]),source,y,d,d,0,0,1,1);
                screen.brightness=1;
                for(CObject badge:moves)if(y(badge)>=280&&x(badge)==x(teamMembers[swap.from]))
                    screen.image(tex(badge),source,y,d,d,0,0,1,1);
            }
        }
        if(swap.over>=0){
            float dest=roster.x(swap.over,true)-d/2;
            screen.rect(dest,y,d,d,0x40ffdf60);
            screen.rect(dest-edge,y-edge,d+2*edge,edge,0xffffdc55);
            screen.rect(dest-edge,y+d,d+2*edge,edge,0xffffdc55);
            screen.rect(dest-edge,y,edge,d,0xffffdc55);
            screen.rect(dest+d,y,edge,d,0xffffdc55);
        }
        // Lift the portrait clear of the fingertip, including at either edge.
        float size=d*1.1f;
        float left=Math.max(edge,Math.min(w-size-edge,swap.fingerX-size/2));
        float top=Math.max(edge,Math.min(h-size-edge,swap.fingerY-size-d*.62f));
        screen.rect(left-edge,top,size+edge*2,size+edge*2,0x95010b27);
        screen.rect(left-edge,top-edge,size+edge*2,size+edge*2,0xffffe47c);
        screen.image(tex(swap.portrait()),left,top,size,size,0,0,1,1);
    }
    private void portrait(CObject o,boolean badge){
        boolean team=y(o)>=280;
        int i=team?Math.round((x(o)-95)/62f):candidates.indexOf(o);
        if(!team&&badge)for(int j=0;j<candidates.size();j++){
            CObject slot=candidates.get(j);
            if(x(slot)==x(o)&&y(slot)==y(o)){i=j;break;}
        }
        if(i<0||team&&i>=8)return;
        float cx=roster.x(i,team),cy=roster.y(i,team),d=roster.size(team);
        if(badge){
            if(screen.image(tex(o),cx-d/2,cy-d/2,d,d,0,0,1,1))take(o);
        }else{
            screen.monochrome=(o.roc.rcSprite.sprEffect&255)==10;
            try{button(o,cx,cy,d,d);}finally{screen.monochrome=false;}
        }
    }
    private void area(){
        CObject actor=obj("freddy"),atlas=obj("map");
        if(!on(obj("mobile touchpad"))||actor==null||atlas==null||visible(obj("black map")))return;
        float tx=(x(actor)+run.rhWindowX)*.1f;
        float ty=(y(actor)+run.rhWindowY)*.1f;
        map.place(w,h,overview,tx,ty);
        float space=map.height;
        if(!screen.image(tex(atlas),0,0,w,space,map.left/FieldLayout.MW,map.top/FieldLayout.MH,
                map.sourceW/FieldLayout.MW,map.sourceH/FieldLayout.MH))return;
        float mx=map.markerX,my=map.markerY,r=map.radius;
        screen.rect(mx-r,my-r,r*2,r*2,0xff10183b);
        screen.rect(mx-r*.86f,my-r*.86f,r*1.72f,r*1.72f,0xffffffff);
        screen.rect(mx-r*.62f,my-r*.62f,r*1.24f,r*1.24f,0xffff3545);
        screen.rect(0,space,w,h-space,0xff122149);
        screen.rect(0,space,w,h*.004f,0xffb5e4ff);
        for(int i=0;i<4;i++)button(obj(HUD[i]),map.cx[i],map.cy[i],map.buttonW,map.buttonH);
        float cy=space+(h-space)*.293f,bh=(h-space)*.384f;
        button(obj("fight!"),w*.133f,cy,w*.225f,bh);
        jumps.sort(Comparator.comparingInt(this::y));
        float size=w*.638f/Math.max(jumps.size(),1);
        for(int i=0;i<jumps.size();i++)button(jumps.get(i),w*.25f+(i+.5f)*size,cy,size*.93f,bh);
        button(obj("warp select 1"),w*.916f,cy,w*.049f,bh*.65f);
        button(obj("warp select 2"),w*.971f,cy,w*.049f,bh*.65f);
        take(obj("jump warp"));take(obj("map mobile"));take(obj("overlay 2"));
        field=true;
    }
    private void battle(){
        bg("background");
        screen.rect(0,0,w,h,0x6305142a);
        moves.sort(Comparator.comparingInt(this::y));
        summaries.sort(Comparator.comparingInt(this::y));
        if(moves.size()==summaries.size()&&moves.size()<=5){
            float row=.754f*h/Math.max(4,moves.size());
            for(int i=0;i<moves.size();i++){
                CObject b=moves.get(i),label=summaries.get(i);
                if(!(label instanceof CText))continue;
                CImage image=OpenGL.LabelImage.get((CText)label);
                if(image==null||!screen.valid(image.texture())||!screen.valid(tex(b)))continue;
                float scale=Math.min(w*.89f/b.hoImgWidth,row*.949f/b.hoImgHeight);
                float cy=h*.025f+row*(i+.5f);
                button(b,w*.5f,cy,scale*b.hoImgWidth,scale*b.hoImgHeight);
                float dx=x(label)-x(b)-label.hoImgWidth/2f,dy=y(label)-y(b)-label.hoImgHeight/2f;
                screen.image(image.texture(),w*.5f+dx*scale,cy+dy*scale,label.hoImgWidth*scale,label.hoImgHeight*scale,0,0,1,1);
                take(label);
            }
        }
        button("mobile run button",.23f,.882f,.35f,.185f);
        button("skip",.585f,.882f,.2f,.17f);
        button("switch parties",.83f,.882f,.2f,.17f);
        if(next.containsValue(obj("switch parties"))&&next.containsValue(obj("skip"))){
            take(obj("open")); take(obj("open 2"));
        }else button("open",.74f,.882f,.2f,.17f);
    }
    private void render(){
        targets.clear();field=interactive=partyLive=false;next.clear();
        if(host.app==null||host.app.frame==null||run==null||run.rhObjectList==null||host.app.appRunningState!=3){
            active=-1;cancel();host.stopStick();return;
        }
        scene=host.app.currentFrame;
        if(scene!=active){cancel();active=scene;host.stopStick();}
        byName.clear();buttons.clear();moves.clear();summaries.clear();grid.clear();jumps.clear();
        for(CObject o:run.rhObjectList){
            if(o==null||o.hoOiList==null||o.roc==null||o.roc.rcSprite==null)continue;
            String s=name(o);
            if(!byName.containsKey(s)||on(o))byName.put(s,o);
            if(scene==5||scene==6){
                // Motion generators were authored just outside the original camera.
                if(scene==5&&(s.equals("leaf gen")||s.equals("make bird"))&&visible(o))take(o);
                // Cover the new margin with the same light and transition layers.
                // Keep both axes equal and leave the world and HUD at native scale.
                boolean effect=scene==5?(o.hoLayer==4||o.hoLayer==9):
                    ((o.hoLayer>=8&&o.hoLayer<=10)||o.hoLayer==20);
                if(effect&&o.ros!=null&&o.hoImgWidth>=800&&o.hoImgWidth<=830&&
                   o.hoImgHeight>=300&&o.roc.rcScaleX==1f&&!(o instanceof CText)){
                    o.setScale(1.15f,1.15f,true);
                }
            }
            if(!on(o))continue;
            if(s.startsWith("mobile touchpad"))take(o);
            if(scene==20&&s.equals("active 8")||scene==30&&s.equals("active 15"))take(o);
            if(scene==4&&!s.equals("party select icon")&&o.hoImgWidth==60&&o.hoImgHeight==60)moves.add(o);
            if(scene==4&&s.equals("attack button"))summaries.add(o);
            if(scene==2&&s.equals("start"))buttons.add(o);
            if(scene==3&&s.startsWith("btt ")&&o.hoLayer>=4&&!s.contains("return"))grid.add(o);
            if((scene==14||scene==15)&&s.equals("item box"))grid.add(o);
            if(scene==4&&s.equals("party select icon")||scene==8&&s.equals("chip")||scene==13&&s.equals("byte icon"))grid.add(o);
            if(scene==5&&s.startsWith("warp button "))jumps.add(o);
            if(scene==6&&s.equals("attack button"))moves.add(o);
            if(scene==6&&s.equals("attack.button name"))summaries.add(o);
        }
        String fadeName=scene==25?"starting cutscene fade":scene==6?"fade in":scene==5||scene==4||scene==13?"active 41":"fade";
        CObject fade=obj(fadeName);
        float light=visible(fade)&&fade.hoImgWidth>=795?1-alpha(fade)/255f:1;
        if(light<.02f||run.rhLoopCount<(scene==5?3:2)){cancel();host.stopStick();return;}
        interactive=light>=.90f;
        if(host.aiming()){
            if(scene==2||scene==3)landscape();
            else bg(scene==6?"background":"spr background");
            host.drawPointer(screen);
        }else switch(scene){
            case 2:title();break;
            case 3:files();break;
            case 4:party();break;
            case 5:area();break;
            case 6:battle();break;
            case 8:case 13:
                bg("bg");
                button("done",.5f,.57f,.52f,.172f);
                button("reset",.5f,.81f,.38f,.149f);
                button("left",.15f,.27f,.23f,.153f);
                button("right",.85f,.27f,.23f,.153f);
                break;
            case 14:case 15:
                bg("background");screen.rect(0,0,w,h,0x65091420);
                button("done",.5f,.79f,.54f,.185f);break;
            case 25:
                button("spr next arrow",.5f,.48f,.21f,.21f);
                button("btt done",.5f,.5f,.55f,.17f);
                button("btt skip",.5f,.866f,.35f,.125f);
                if(on(obj("btt skip")))take(obj("overlay 2"));break;
            case 31:
                // The title is drawn as a backdrop, outside the live object list.
                if(run.rhLoopCount<3||OpenGL.WorldView.spaceTitle(host.app))take(obj("active 19"));
                else if(on(obj("mobile touchpad")))button("active 19",.5f,.52f,.35f,.37f);
                break;
            case 36:
                CObject voices=control("active 11"),tick=control("active 12");
                if(voices!=null&&voices.hoImgWidth>0&&voices.hoImgWidth<110&&y(voices)>440){
                    float scale=Math.min(w*.53f/voices.hoImgWidth,h*.16f/voices.hoImgHeight);
                    button(voices,w*.5f,h*.52f,w*.53f,h*.16f);
                    if(tick!=null&&y(tick)>440&&next.containsValue(voices)){
                        float dx=x(tick)-x(voices)-tick.hoImgWidth/2f;
                        float dy=y(tick)-y(voices)-tick.hoImgHeight/2f;
                        if(screen.image(tex(tick),w*.5f+dx*scale,h*.52f+dy*scale,
                                tick.hoImgWidth*scale,tick.hoImgHeight*scale,0,0,1,1))take(tick);
                    }
                }
                break;
            case 42:
                bg("spr background");
                button("btt apply",.5f,.48f,.55f,.17f);
                button("btt exit",.5f,.78f,.4f,.132f);break;
            default:
                button("done",.5f,.7f,.52f,.18f);
                button("btt skip",.5f,.87f,.37f,.12f);
        }
        if(light<1)screen.rect(0,0,w,h,(int)(255*(1-light))<<24);
        if(!partyLive&&swap.active()){swap.cancel();padSlot=-1;}
        if(!interactive){targets.clear();cancel();host.stopStick();}
    }
    void draw(LiveDisplay lower,CRun current){
        if(!lower.begin(SurfaceView.inst)){restore();return;}
        screen=lower;run=current;w=lower.w;h=lower.h;
        boolean swapped;
        try{render();}finally{swapped=lower.end();}
        if(swapped)commit();else restore();
    }
    private Target hit(float x,float y){
        for(Target t:targets)if(t.rect.contains(x,y)&&t.alive())return t;
        return null;
    }
    private void fire(CObject o){
        if(o==null||host.app==null||host.app.run!=run||host.app.currentFrame!=scene||!on(o))return;
        if(o.hoNumber<0||o.hoNumber>=run.rhObjectList.length||run.rhObjectList[o.hoNumber]!=o)return;
        if(scene==4&&!summaries.contains(o)){moveIndex=0;inspecting=null;}
        if(scene==36&&"active 11".equals(name(o)))host.tap(13,467);
        else host.tap(x(o),y(o));
        selected=null;
    }
    private void drop(){
        // A tap on a now-equipped roster member shows the native stats and
        // move list. Team-to-team drags leave the current preview alone.
        CObject preview=swap.release(run);
        if(preview!=null)fire(preview);
    }
    boolean touch(MotionEvent e){
        float x=e.getX(),y=e.getY();Target target=hit(x,y);
        CObject current=target==null?null:target.object;
        if(!ready()||e.getPointerCount()!=1||e.getActionMasked()==MotionEvent.ACTION_CANCEL){cancel();return true;}
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                if(partyLive){
                    padSlot=-1;
                    int slot=roster.slotAt(x,y);
                    if(slot>=0)current=teamMembers[slot];
                    swap.start(run,current,slot,x,y,roster.size(true));
                }
                if(scene==31&&current!=null&&current==obj("active 19")){
                    host.nativePad.lock(true);return true;
                }
                selected=null;pressed=current;px=x;py=y;tapMap=current==null&&field&&x<map.width&&y<map.height;pressTime=SystemClock.uptimeMillis();break;
            case MotionEvent.ACTION_MOVE:
                if(partyLive&&swap.move(roster,x,y)){pressed=null;return true;}
                if(pressed!=current)pressed=null;
                if(field&&tapMap&&Math.hypot(x-px,y-py)>Math.min(w,h)*.045f){dragMap=true;tapMap=false;}
                if(field&&dragMap)host.steer((x-px)/w*10,(y-py)/w*10);
                break;
            case MotionEvent.ACTION_UP:
                if(partyLive&&swap.move(roster,x,y)){
                    drop();pressed=null;return true;
                }
                swap.cancel();
                if(scene==31)host.nativePad.lock(false);
                if(dragMap){host.stopStick();dragMap=false;}
                else if(pressed!=null&&pressed==current)fire(pressed);
                else if(field&&tapMap&&SystemClock.uptimeMillis()-pressTime<550)overview=!overview;
                pressed=null;tapMap=false;break;
        }
        return true;
    }
    boolean field(){return field;}
    void zoom(){overview=!overview;}
    private void navigateGrid(int key){
        if(partyLive){
            Target from=null,best=null;
            for(Target t:targets)if(t.object==selected)from=t;
            float score=Float.MAX_VALUE;
            for(Target t:targets)if(grid.contains(t.object)){
                float u=t.rect.centerX(),v=t.rect.centerY();
                float value=v*w+u;
                if(from!=null){
                    float dx=u-from.rect.centerX(),dy=v-from.rect.centerY();
                    float ahead=key==19?-dy:key==20?dy:key==21?-dx:dx;
                    float across=Math.abs(key<=20?dx:dy);
                    if(ahead<=1||key>=21&&across>1)continue;
                    value=ahead+across*.75f;
                }
                if(value<score){best=t;score=value;}
            }
            if(best!=null)selected=best.object;
            return;
        }
        // Use actual icon centres so both the party and loadout layouts work.
        if(!grid.contains(selected)){
            selected=Collections.min(grid,Comparator.comparingInt(o->y(o)*1000+x(o)));
            return;
        }
        int best=Integer.MAX_VALUE;
        CObject candidate=null;
        for(CObject o:grid){
            int dx=x(o)-x(selected),dy=y(o)-y(selected);
            int ahead=key==19?-dy:key==20?dy:key==21?-dx:dx;
            int cross=Math.abs(key<=20?dx:dy);
            if(ahead<=0||cross>ahead/2)continue;
            int score=ahead+4*cross;
            if(score<best){best=score;candidate=o;}
        }
        if(candidate!=null)selected=candidate;
    }
    void releasePartyButton(boolean canceled){
        if(padSlot<0)return;
        CObject source=swap.portrait();
        padSlot=-1;
        if(canceled||!partyLive||!ready()||source==null){cancel();return;}
        if(!swap.dragging){
            // Preserve the game's normal portrait tap on a short press.
            swap.cancel();
            fire(source);
            selected=source;
            return;
        }
        CObject focus=swap.over<0||teamMembers[swap.over]==null?source:teamMembers[swap.over];
        drop();
        selected=focus;
    }
    boolean pad(int key){
        if(!ready())return false;
        if(padSlot>=0&&(key==20||key==21||key==22)){
            padSlot=Math.max(0,Math.min(7,padSlot+(key==21?-1:key==22?1:0)));
            swap.move(roster,roster.x(padSlot,true),roster.y(padSlot,true));
            return true;
        }
        if(swap.active()){cancel();return true;}
        if(partyLive&&key==100){
            if(!summaries.isEmpty()){
                summaries.sort(Comparator.comparingInt(o->y(o)*1000+x(o)));
                inspecting=summaries.get(moveIndex++%summaries.size());
                CObject focus=selected;
                fire(inspecting);
                selected=focus;
            }
            return true;
        }
        if(key==96&&scene==25){host.tap(390,226);return true;}
        if(key==96&&scene==0){host.tap(400,240);return true;}
        if(key==97){
            if(grid.contains(selected)){selected=null;return true;}
            for(String n:new String[]{"btt cancel","btt return modifiers","btt return badges","btt return creation","btt return main","btt exit","done","active 2"})
                if(on(obj(n))&&(!n.equals("active 2")||scene==4)){fire(obj(n));return true;}
            return false;
        }
        if(!grid.isEmpty()){
            if(key>=19&&key<=22){navigateGrid(key);return true;}
            if(key==99){fire(obj(scene==4?"active 2":"done"));return true;}
            if((key==96||key==66)&&grid.contains(selected)){
                if(partyLive){
                    for(Target t:targets)if(t.object==selected){
                        float cx=t.rect.centerX(),cy=t.rect.centerY();
                        int slot=roster.slotAt(cx,cy);
                        swap.start(run,selected,slot,cx,cy,roster.size(true));
                        if(swap.active()){
                            padSlot=slot<0?0:slot;
                            return true;
                        }
                        break;
                    }
                }
                CObject o=selected;fire(o);selected=o;return true;
            }
        }
        if(field){
            if(key==99){zoom();return true;}
            if(key==100){fire(obj("party"));return true;}
            if(key==102){fire(obj("chips"));return true;}
            if(key==103){fire(obj("chips 2"));return true;}
            if(key==96){fire(obj("fight!"));return true;}
            return false;
        }
        if((scene==4||scene==8||scene==13)&&(key==102||key==103)){
            fire(obj(scene==4?(key==102?"up scroll":"up scroll 2"):(key==102?"left":"right")));return true;
        }
        ArrayList<CObject> items=new ArrayList<>();
        for(Target t:targets)if(t.alive())items.add(t.object);
        if(items.isEmpty())return false;
        int i=items.indexOf(selected),n=items.size();
        if(key==96||key==66){
            if(i<0&&scene==6&&moves.isEmpty())return true;
            if(i<0&&scene==3&&items.contains(obj("btt continue")))i=items.indexOf(obj("btt continue"));
            if(i<0&&scene==3&&items.contains(obj("btt new game"))&&!items.contains(obj("btt continue")))i=items.indexOf(obj("btt new game"));
            fire(items.get(i<0?0:i));return true;
        }
        if(key>=19&&key<=22){
            selected=items.get(Math.floorMod(Math.max(0,i)+((key==19||key==21)?-1:1),n));return true;
        }
        return false;
    }
}
