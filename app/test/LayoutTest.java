package com.refreshed.androidport;

final class LayoutTest {
    public static void main(String[] args){
        FieldLayout m=new FieldLayout();
        PartyLayout p=new PartyLayout();
        int parties=0;
        int checks=0;
        for(int w:new int[]{1240,1080,1440,1620,1728,1920}){
            int h=1080;
            for(int n=0;n<=24;n++){
                p.place(w,h,n);
                for(int i=0;i<8;i++){
                    assert p.slotAt(p.x(i,true),p.y(i,true))==i;
                    assert p.slotAt(p.x(i,true),p.y(i,true)-p.size(true))==-1;
                }
                assert p.slotAt(w/2f,p.y(0,true))==-1;
                assert p.slotAt(p.x(7,true),h*.88f)==-1;
                for(int i=0;i<n+8;i++){
                    boolean team=i>=n;
                    int k=team?i-n:i;
                    float x=p.x(k,team),y=p.y(k,team),r=p.size(team)/2;
                    assert x>=r&&x+r<=w&&y-r>=.122f*h&&y+r<=.774f*h;
                    for(int j=0;j<i;j++){
                        boolean other=j>=n;
                        int l=other?j-n:j;
                        float gap=r+p.size(other)/2;
                        assert Math.abs(x-p.x(l,other))>=gap||Math.abs(y-p.y(l,other))>=gap;
                    }
                }
                parties++;
            }
            for(boolean full:new boolean[]{false,true}){
                for(float x:new float[]{0,370,1114})for(float y:new float[]{0,158,455}){
                    m.place(w,h,full,x,y);
                    assert Math.abs(m.width/m.sourceW-m.height/m.sourceH)<.001;
                    assert m.left>=0 && m.left+m.sourceW<1114.01 && m.top>=0 && m.top+m.sourceH<455.01;
                    assert !full || (m.sourceW==1114 && Math.abs(m.sourceH-455)<.01);
                    assert m.markerX>=m.radius && m.markerX+m.radius<=m.width+.001;
                    assert m.markerY>=m.radius && m.markerY+m.radius<=m.height+.001;
                    for(int i=0;i<4;i++){
                        float left=m.cx[i]-m.buttonW/2,top=m.cy[i]-m.buttonH/2;
                        assert left>=0 && top>=0 && left+m.buttonW<=w && top+m.buttonH<=h;
                        assert left>=m.width || top>=m.height;
                        for(int j=0;j<i;j++)assert Math.abs(m.cx[i]-m.cx[j])>=m.buttonW || Math.abs(m.cy[i]-m.cy[j])>=m.buttonH;
                    }
                    checks++;
                }
            }
        }
        System.out.println(checks+" map layouts and "+parties+" party layouts passed");
    }
}
