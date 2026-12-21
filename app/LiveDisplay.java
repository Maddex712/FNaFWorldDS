package com.refreshed.androidport;

import android.content.Context;
import Runtime.SurfaceView;
import android.graphics.PixelFormat;
import android.util.Log;
import android.view.SurfaceHolder;
import java.nio.*;
import javax.microedition.khronos.egl.*;
import static android.opengl.GLES20.*;

/** Display the running game's GPU textures directly. No image export or pixel readback. */
final class LiveDisplay extends android.view.SurfaceView implements SurfaceHolder.Callback {
    private final EGL10 egl=(EGL10)EGLContext.getEGL();
    private EGLContext ctx, source, previous;
    private EGLSurface surface,draw,read;
    private EGLDisplay display;
    private int program, loc, mode, tint;
    private final FloatBuffer verts=ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private boolean ready;
    private final DualActivity owner;
    float w,h,brightness=1;
    boolean monochrome;
    LiveDisplay(Context c,DualActivity host){
        super(c);owner=host;
        getHolder().setFormat(PixelFormat.OPAQUE);
        getHolder().addCallback(this);
        setOnTouchListener((v,e)->owner.lowerTouch(e));
    }
    public void surfaceCreated(SurfaceHolder hd){ready=true;}
    public void surfaceChanged(SurfaceHolder hd,int fmt,int width,int height){
        w=width;h=height;Log.i("WorldDual","lower "+width+"x"+height);
    }
    public void surfaceDestroyed(SurfaceHolder hd){ready=false;destroy();owner.restore();}
    private static int shader(int type,String src){
        int s=glCreateShader(type);glShaderSource(s,src);glCompileShader(s);
        int[] ok={0};glGetShaderiv(s,GL_COMPILE_STATUS,ok,0);
        if(ok[0]==0)throw new IllegalStateException(glGetShaderInfoLog(s));
        return s;
    }
    private void init(){
        int vs=shader(GL_VERTEX_SHADER,"attribute vec4 a; varying vec2 uv;void main(){uv=a.zw;gl_Position=vec4(a.xy,0.,1.);}");
        int fs=shader(GL_FRAGMENT_SHADER,"precision mediump float;uniform sampler2D tex;uniform vec4 ink;uniform int mode;varying vec2 uv;void main(){vec4 c=mode==0?ink:texture2D(tex,uv)*ink;if(mode==2)c.rgb=vec3(dot(c.rgb,vec3(.299,.587,.114)));gl_FragColor=c;}");
        program=glCreateProgram();glAttachShader(program,vs);glAttachShader(program,fs);glLinkProgram(program);
        glDeleteShader(vs);glDeleteShader(fs);glUseProgram(program);
        loc=glGetAttribLocation(program,"a");mode=glGetUniformLocation(program,"mode");tint=glGetUniformLocation(program,"ink");
        glEnableVertexAttribArray(loc);glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
    }
    void destroy(){
        if(display!=null){
            if(surface!=null && surface!=EGL10.EGL_NO_SURFACE)egl.eglDestroySurface(display,surface);
            if(ctx!=null && ctx!=EGL10.EGL_NO_CONTEXT)egl.eglDestroyContext(display,ctx);
        }
        display=null;ctx=null;surface=null;source=null;program=0;
    }
    boolean begin(SurfaceView original){
        if(!ready||w<=0||h<=0||original==null||original.eglContext==null||original.eglDisplay==null||original.eglConfig==null)return false;
        if(!original.eglContext.equals(source)){
            destroy();
            display=original.eglDisplay;
            source=original.eglContext;
            int[] version={2};
            egl.eglQueryContext(display,source,0x3098,version);
            ctx=egl.eglCreateContext(display,original.eglConfig,source,new int[]{0x3098,Math.max(2,version[0]),EGL10.EGL_NONE});
            if(ctx==EGL10.EGL_NO_CONTEXT)throw new IllegalStateException("EGL context "+egl.eglGetError());
            surface=egl.eglCreateWindowSurface(display,original.eglConfig,getHolder(),null);
            if(surface==EGL10.EGL_NO_SURFACE)throw new IllegalStateException("EGL window "+egl.eglGetError());
            Log.i("WorldDual","shared ES "+version[0]);
        }
        previous=egl.eglGetCurrentContext();draw=egl.eglGetCurrentSurface(EGL10.EGL_DRAW);read=egl.eglGetCurrentSurface(EGL10.EGL_READ);
        if(!egl.eglMakeCurrent(display,surface,surface,ctx))return false;
        if(program==0)init();
        glViewport(0,0,(int)w,(int)h);
        glClearColor(0,0,0,1);glClear(GL_COLOR_BUFFER_BIT);brightness=1;
        return true;
    }
    boolean end(){
        try{return egl.eglSwapBuffers(display,surface);}
        finally{egl.eglMakeCurrent(display,draw,read,previous);}
    }
    private void quad(float x,float y,float width,float height,float u,float v,float du,float dv){
        float l=2*x/w-1,r=2*(x+width)/w-1,top=1-2*y/h,b=1-2*(y+height)/h;
        verts.clear();
        verts.put(l).put(top).put(u).put(v).put(l).put(b).put(u).put(v+dv);
        verts.put(r).put(top).put(u+du).put(v).put(r).put(b).put(u+du).put(v+dv);
        verts.position(0);
        glVertexAttribPointer(loc,4,GL_FLOAT,false,16,verts);glDrawArrays(GL_TRIANGLE_STRIP,0,4);
    }
    void rect(float x,float y,float width,float height,int color){
        glUniform1i(mode,0);
        glUniform4f(tint,((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f,(color>>>24)/255f);
        quad(x,y,width,height,0,0,1,1);
    }
    boolean valid(int id){return id>0&&glIsTexture(id);}
    boolean image(int id,float x,float y,float width,float height,float u,float v,float du,float dv){
        if(!valid(id))return false;
        glBindTexture(GL_TEXTURE_2D,id);
        glUniform1i(mode,monochrome?2:1);glUniform4f(tint,brightness,brightness,brightness,1);
        quad(x,y,width,height,u,v,du,dv);return true;
    }
}
