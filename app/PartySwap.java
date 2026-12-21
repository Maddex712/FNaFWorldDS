package com.refreshed.androidport;

import Expressions.CValue;
import Objects.CCounter;
import Objects.CObject;
import RunLoop.CRun;
import java.util.Arrays;

/** Refreshed 1.6.1 redraws the teams from eight counters. The game's own
 * membership flags also drive eligibility on subsequent roster taps. */
final class PartySwap {
    private final CCounter[] slots=new CCounter[8];
    private final int[] before=new int[8];
    private CCounter lock,editable;
    private CRun owner;
    private CObject source,equipped,owned,general,selection;
    private int incoming,count;
    private boolean rosterSource;
    private short creation;
    private float startX,startY,threshold;
    float fingerX,fingerY;
    int from=-1,over=-1;
    boolean dragging;
    boolean active(){return source!=null;}
    CObject portrait(){return source;}

    void cancel(){
        from=over=-1;
        dragging=false;
        owner=null;source=lock=editable=null;
        equipped=owned=general=selection=null;
        incoming=count=0;rosterSource=false;
        Arrays.fill(slots,null);
    }
    private boolean live(CObject o){
        return o!=null&&o.hoNumber>=0&&o.hoNumber<owner.rhObjectList.length
            &&owner.rhObjectList[o.hoNumber]==o&&(o.hoFlags&1)==0;
    }
    private CValue value(CObject o,int index){
        if(!live(o)||o.rov==null||o.rov.rvValues==null||index<0||index>=o.rov.rvValues.length)return null;
        return o.rov.rvValues[index];
    }
    private boolean equalsValue(CObject o,int index,int expected){
        CValue v=value(o,index);
        return v!=null&&v.getInt()==expected;
    }
    boolean unchanged(){
        if(owner==null||owner.rhObjectList==null||owner.bPaused||owner.rhQuit!=0
                ||!live(lock)||!live(editable)||lock.rsValue==null||editable.rsValue==null
                ||lock.rsValue.getInt()!=0||editable.rsValue.getInt()!=1
                ||!live(source)||source.hoCreationId!=creation||!GameDeck.visible(source))return false;
        for(int i=0;i<8;i++)if(!live(slots[i])||slots[i].rsValue==null||slots[i].rsValue.getInt()!=before[i])return false;
        if(rosterSource&&(!equalsValue(source,0,incoming)||!equalsValue(source,1,1)
                ||!equalsValue(owned,incoming-1,1)||source.roc==null||source.roc.rcSprite==null
                ||(source.roc.rcSprite.sprEffect&255)==10))return false;
        return from>=0||equalsValue(equipped,incoming-1,0)&&equalsValue(general,6,count);
    }
    void start(CRun run,CObject icon,int slot,float x,float y,float size){
        cancel();
        if(icon==null||!GameDeck.name(icon).equals("party select icon"))return;
        for(CObject o:run.rhObjectList){
            if(o==null)continue;
            String s=GameDeck.name(o);
            if(s.equals("character equipped list"))equipped=o;
            else if(s.equals("have check"))owned=o;
            else if(s.equals("general value"))general=o;
            else if(s.equals("select"))selection=o;
            if(!(o instanceof CCounter))continue;
            if(s.equals("party lock"))lock=(CCounter)o;
            else if(s.equals("free to pick?"))editable=(CCounter)o;
            else if(s.length()==6&&s.startsWith("slot ")){
                int i=s.charAt(5)-'1';
                if(i>=0&&i<8)slots[i]=(CCounter)o;
            }
        }
        for(int i=0;i<8;i++){
            if(slots[i]==null||slots[i].rsValue==null){cancel();return;}
            before[i]=slots[i].rsValue.getInt();
            if(before[i]>0)count++;
        }
        owner=run;source=icon;creation=icon.hoCreationId;
        rosterSource=slot<0;
        if(rosterSource){
            CValue id=value(icon,0);
            incoming=id==null?0:id.getInt();
            // A roster entry already in the party moves with its old slot.
            for(int i=0;i<8;i++)if(before[i]==incoming){slot=i;break;}
        }else incoming=before[slot];
        from=slot;
        if(incoming<=0||!unchanged()){cancel();return;}
        startX=x;startY=y;threshold=size*.14f;
    }
    private boolean accepts(int i){
        if(i<0||i==from||before[i]==incoming)return false;
        if(from>=0)return before[i]>0;
        // Fusion appends at count + 1. Leaving a hole lets the next native
        // roster tap overwrite a member and strand their equipped flag.
        return before[i]==0?i==count:equalsValue(equipped,before[i]-1,1);
    }
    int nextEmpty(){return from<0&&count<8&&before[count]==0?count:-1;}
    boolean move(PartyLayout layout,float x,float y){
        if(!active())return false;
        if(!dragging&&Math.hypot(x-startX,y-startY)<threshold)return false;
        dragging=true;fingerX=x;fingerY=y;
        int i=layout.slotAt(x,y);
        over=accepts(i)?i:-1;
        return true;
    }
    CObject release(CRun current){
        CObject preview=null;
        if(dragging&&over>=0&&owner==current&&unchanged()&&accepts(over)){
            // All mutations finish on the UI thread before Fusion's next tick.
            // IDs are 1-based, while the two character tables start at zero.
            int outgoing=before[over];
            if(from>=0)slots[from].cpt_Change(new CValue(outgoing));
            else{
                if(outgoing!=0)value(equipped,outgoing-1).forceInt(0);
                else value(general,6).forceInt(count+1);
                value(equipped,incoming-1).forceInt(1);
            }
            slots[over].cpt_Change(new CValue(incoming));
            // Don't leave a previous tap armed for the next roster selection.
            if(equalsValue(selection,0,1)&&value(selection,1)!=null){
                value(selection,0).forceInt(0);
                value(selection,1).forceInt(0);
                // Park the SELECT badge at its authored off-screen position.
                CRun.setXPosition(selection,-38);
                CRun.setYPosition(selection,156);
            }
            if(rosterSource)preview=source;
        }
        cancel();
        return preview;
    }
}
