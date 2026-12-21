package com.refreshed.androidport;

/** Each live page can have a different number of characters. */
final class PartyLayout {
    private int columns,rows,count;
    private float width,height,step,teamStep;
    void place(float w,float h,int n){
        width=w;height=h;count=n;
        columns=n<=8?4:n<=10?5:n<=12?6:n<=14?7:8;
        rows=Math.max(1,(n+columns-1)/columns);
        step=Math.min(.952f*w/columns,.446f*h/rows);
        teamStep=Math.min(.944f*w/8,.142f*h);
    }
    float size(boolean team){return .94f*(team?teamStep:step);}
    int slotAt(float x,float y){
        if(teamStep<=0||Math.abs(y-y(0,true))>teamStep*.5f)return -1;
        for(int i=0;i<8;i++)if(Math.abs(x-x(i,true))<=teamStep*.5f)return i;
        return -1;
    }
    float x(int i,boolean team){
        if(team)return width/2+(i-3.5f+(i<4?-.085f:.085f))*teamStep;
        int span=Math.min(columns,count-i/columns*columns);
        return width/2+(i%columns-(span-1)*.5f)*step;
    }
    float y(int i,boolean team){
        return team?.678f*height:.35f*height+(i/columns-(rows-1)*.5f)*step;
    }
}
