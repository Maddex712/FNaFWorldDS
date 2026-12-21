# Compile-time signatures of public fields and calls used in Refreshed 1.6.1.
# None of these interfaces ship. The installed dependency provides all definitions.
types={
"com.refreshed.androidport.Main":"extends MMFRuntime {}",
"Runtime.MMFRuntime":"""extends android.app.Activity {
    public Application.CRunApp app;
    public int viewportX,viewportY,viewportWidth,viewportHeight;
    public float scaleX,scaleY; public void updateViewport(){}
    public void runOnRuntimeThread(Runnable r){}
}""",
"Application.CRunApp":"""{
    public static boolean allSoundsPreLoaded;
    public static boolean WAIT4ALL;
    public Banks.CSoundBank soundBank;
    public Application.CSoundPlayer soundPlayer;
    public Banks.CImageBank imageBank;
    public int currentFrame,appRunningState,gaCxWin,gaCyWin,widthSetting,gaFrameRate;
    public Application.CRunFrame frame;
    public RunLoop.CRun run;
}""",
"Application.CSoundPlayer":"{public Banks.SoundPoolSounds soundPoolSound;}",
"Banks.CSoundBank":"{public int[] handleToSoundID;public Banks.CSound[] sounds;}",
"Banks.CSound":"{public int soundID;public int load(short handle,int priority){return 0;}}",
"Banks.SoundPoolSounds":"""{
    public android.media.SoundPool getSoundPool(){return null;}
}""",
"Banks.SoundPoolSounds$1":"""implements android.media.SoundPool.OnLoadCompleteListener {
    public SoundPoolSounds$1(SoundPoolSounds owner){}
    public void onLoadComplete(android.media.SoundPool pool,int id,int status){}
}""",
"Application.CRunFrame":"{ public String frameName; public int frameAlpha,leWidth; }",
"RunLoop.CRun":"""{
    public static native void setXPosition(Objects.CObject o,int x);
    public static native void setYPosition(Objects.CObject o,int y);
    public int rhWindowX,rhWindowY,rhLoopCount,rhLevelSx,rhLevelSy;
    public short rhQuit;
    public int rhQuitParam;
    public Objects.CObject[] rhObjectList;
    public boolean bPaused;
    public void pause(){}
    public void resume(){}
}""",
"RunLoop.CObjInfo":"{ public String oilName; }",
"Objects.CText":"extends CObject {public OpenGL.CTextSurface textSurface;}",
"OpenGL.CTextSurface":"{CTextSurface$CTextTexture textTexture;}",
"OpenGL.CTextSurface$CTextTexture":"extends Banks.CImage {}",
"Objects.CObject":"""{
    public Values.CRVal rov;
    public RunLoop.CObjInfo hoOiList; public void setScale(float x,float y,boolean smooth){}
    public int hoX,hoY,hoImgXSpot,hoImgYSpot,hoImgWidth,hoImgHeight,hoLayer;
    public short hoType,hoFlags,hoNumber,hoCreationId;
    public Sprites.CRSpr ros;
    public Objects.CRCom roc;
}""",
"Values.CRVal":"{public Expressions.CValue[] rvValues;}",
"Expressions.CValue":"{public CValue(int x){} public native int getInt(); public native void forceInt(int x);}",
"Objects.CCounter":"extends CObject {public Expressions.CValue rsValue; public native void cpt_Change(Expressions.CValue v);}",
"Objects.CRCom":"{public float rcScaleX; public short rcImage; public Sprites.CSprite rcSprite;}",
"Sprites.CSprite":"{public int sprFlags,sprEffect;}",
"Runtime.SurfaceView":"""{
    public static SurfaceView inst; public OpenGL.GLRenderer renderer;
    public javax.microedition.khronos.egl.EGLConfig eglConfig;
    public javax.microedition.khronos.egl.EGLContext eglContext;
    public javax.microedition.khronos.egl.EGLDisplay eglDisplay;
    public boolean makeCurrent(){return false;}
}""",
"Banks.CImageBank":"{public CImage getImageFromHandle(short id){return null;}}",
"OpenGL.ITexture":"{public int getWidth(){return 0;}public int getHeight(){return 0;}}",
"Banks.CImage":"extends OpenGL.ITexture {public native short getHandle(); public native int getXSpot();public native int getYSpot();public native int texture(); public native int getWidth();public native int getHeight();}",
"Sprites.CRSpr":"{ public short rsFlags; public int rsEffectParam; }"
}
def make_stubs(t):
    files=[]
    for name,body in types.items():
        ns,cl=name.rsplit('.',1)
        file=t/(cl+'.java')
        file.write_text('package '+ns+'; import Runtime.MMFRuntime; public class '+cl+' '+body)
        files.append(file)
    return files
