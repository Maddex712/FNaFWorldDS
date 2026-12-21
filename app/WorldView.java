package OpenGL;

import Application.CRunApp;
import Banks.CImage;
import Runtime.SurfaceView;

/** The native renderer owns the GL context. Only adapt the draw coordinates. */
public final class WorldView extends ForwardRenderer {
    private final CRunApp app;
    private boolean party,intro;
    private int spaceTitleTick=-10;
    public static boolean spaceTitle(CRunApp app){
        if(!(inst instanceof WorldView)||app.run==null)return false;
        int age=app.run.rhLoopCount-((WorldView)inst).spaceTitleTick;
        return age>=0&&age<=2;
    }
    private WorldView(GLRenderer base,CRunApp app){super(base);this.app=app;}
    public static void install(CRunApp app){
        SurfaceView v=SurfaceView.inst;
        if(v!=null&&v.renderer!=null&&!(v.renderer instanceof WorldView))
            inst=v.renderer=new WorldView(v.renderer,app);
    }
    public static void split(boolean enabled,boolean welcome){
        if(inst instanceof WorldView){
            ((WorldView)inst).party=enabled;
            ((WorldView)inst).intro=welcome;
        }
    }
    public static int inset(int f){
        switch(f){
            case 5: case 6: case 9: case 11: case 12: case 20:
            case 31: case 34: case 36: case 47:return 0;
            default:return 27;
        }
    }
    @Override public void renderScaledRotatedImage2(ITexture t,boolean aa,float angle,float sx,float sy,int flags,int x,int y,int effect,int param){
        int f=app.currentFrame;
        if(f!=5&&f!=6&&t instanceof CImage){
            CImage img=(CImage)t;
            int w=img.getWidth(),h=img.getHeight(),id=img.getHandle();
            int left=x-img.getXSpot();
            if(f==31&&id==8670&&app.run!=null)spaceTitleTick=app.run.rhLoopCount;
            if(f==4&&party){
                if(id==3408){
                    // Use the right-hand translucent panel of the native board.
                    pushClip(392,0,462,480);
                    try{base.renderScaledRotatedImage2(t,true,0,2.1f,2.1f,flags,14,240,effect,param);}
                    finally{popClip();}
                    return;
                }
                if(id==3478){x=-53;y=-24;}
                else if(id==10451){x=196;y=26;sx=sy=1.36f;}
                else if(id==10665||id==10452||id==10453||id==-1&&(w==366||w==117))return;
                else if(intro&&(id==-1||x>=570&&w<450))return;
                else if(y>=400&&x>600&&w>=115&&w<=130)return;
                else if(w==60&&h==60&&x<570&&y<346)return;
                else if(x>570&&y>0&&w>=215&&w<450&&h>=150){
                    float scale=Math.min(1.4f,306f/Math.max(w,h));
                    if(x>800)return;
                    x=195+Math.round((x-685)*scale);y=364+Math.round((y-278)*scale);
                    sx*=scale;sy*=scale;
                }else if(w==214&&h==50||id==-1&&w==174){
                    if(x<570)x+=266;
                    else{x-=66;y-=6;}
                }else if(id==-1&&w==214&&x>570){
                    x=622+Math.round((x-688)*1.64f);
                    y=y<100?6:61+Math.round((y-232)*1.64f);
                    sx=sy=1.64f;
                }else if(x>570&&w<=55&&y>=345&&y<405){
                    x=622+Math.round((x-688)*1.64f);y=294;sx*=1.35f;sy*=1.35f;
                }else if(id==-1&&w==133){x=103;y=337;sx=sy=1.4f;}
                else if(id==-1&&w==571)return;
                else x+=27;
            }else if(id==3478&&w>=854)x=(854-w)/2;
            else if((f==8||f==13)&&w<130&&y<370&&(left<0||left+w>800))return;
            else if(f==30&&id==6704)x=Math.min(x,0);
            else if(f==30&&id>=6705&&id<=6707){
                // Identical scale and phase for adjoining 1000-pixel clouds.
                float k=1.068f;
                x=Math.round(x*k);y=Math.round(240+(y-240)*k);
                sx*=k;sy*=k;
            }
            else if(f==20&&id==-1&&w==443)x+=27;
            else x+=inset(f);
            // Fit scenery and fades uniformly. Never recenter a sliding window,
            // a neighbouring page or an off-screen decoration.
            boolean panel=f==3&&id>=12990&&id<12999||id==358||id==3408;
            if(!panel&&w>=795&&w<=850&&angle==0&&sx==1&&sy==1&&h>=150&&Math.abs(left)<=42){
                float scale=855f/w;
                x=Math.round(427+(img.getXSpot()-w*.5f)*scale);
                y+=Math.round((img.getYSpot()-h*.5f)*(scale-1));
                sx=sy=scale;
            }
        }
        base.renderScaledRotatedImage2(t,aa,angle,sx,sy,flags,x,y,effect,param);
    }
    @Override public void renderImage(ITexture t,boolean aa,int x,int y,int w,int h,int effect,int param){
        base.renderImage(t,aa,x+inset(app.currentFrame),y,w,h,effect,param);
    }
}
