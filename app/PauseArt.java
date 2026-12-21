package com.refreshed.androidport;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.util.Log;
import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.util.zip.InflaterInputStream;

/** Read only the menu sprites from Refreshed 1.6.1. Host verifies the APK
 * before the activity can start. Offsets are relative to application.ccn. */
final class PauseArt {
    final Bitmap sky,trees,grass,blue,gold,spark;
    final Bitmap[] wave=new Bitmap[12];
    private static final int[] FRAMES={10696,10713,10720,10721,10891,10892,10908,10909,10910,10911,14366,14367};
    private static volatile PauseArt loaded;
    private static volatile boolean requested;
    static PauseArt current(){return loaded;}
    static synchronized void prepare(Context context){
        if(requested)return;
        requested=true;
        Context app=context.getApplicationContext();
        Thread worker=new Thread(()->{
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            try{
                int raw=app.getResources().getIdentifier("application","raw","com.refreshed.androidport");
                try(AssetFileDescriptor fd=app.getResources().openRawResourceFd(raw);
                    FileInputStream stream=fd.createInputStream()){
                    loaded=new PauseArt(new Bank(stream.getChannel(),fd.getStartOffset()));
                }
            }catch(IOException|RuntimeException e){
                requested=false;
                Log.e("RefreshedPause","Art unavailable",e);
            }
        },"Refreshed menu art");
        worker.start();
    }
    static Typeface face(Context c){
        try{return Typeface.createFromAsset(c.getAssets(),"fonts/berlin sans fb regular.ttf");}
        catch(RuntimeException e){return Typeface.DEFAULT_BOLD;}
    }
    private PauseArt(Bank bank)throws IOException{
        spark=bank.read(47486480,767,12,12);
        trees=bank.read(132752189,320,800,217);
        sky=bank.read(132959210,298,1221,1222);
        grass=bank.read(133424418,316,800,480);
        blue=bank.read(165735163,12957,242,82);
        gold=bank.read(165745810,12959,242,82);
        long pos=208327774;
        for(int i=0;i<wave.length;i++){
            wave[i]=bank.read(pos,FRAMES[i],600,400);
            pos=bank.next;
        }
    }
    private static final class Bank {
        final FileChannel channel;
        final long start;
        long next;
        Bank(FileChannel channel,long start){this.channel=channel;this.start=start;}
        private ByteBuffer bytes(long pos,int length)throws IOException{
            ByteBuffer data=ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN);
            while(data.hasRemaining()){
                if(channel.read(data,start+pos+data.position())<=0)throw new EOFException();
            }
            data.rewind();return data;
        }
        Bitmap read(long pos,int id,int width,int height)throws IOException{
            ByteBuffer head=bytes(pos,22);
            int format=head.getInt(2),n=head.getInt(18);
            if(head.getShort(0)!=id||head.getShort(6)!=width||head.getShort(8)!=height||
                    (format!=1&&format!=4)||n<1||n>400000)
                throw new IOException("Invalid Refreshed image "+id);
            next=pos+22+n;
            int stride=(width+1)&~1;
            byte[] data=new byte[stride*height*2];
            try(DataInputStream in=new DataInputStream(new InflaterInputStream(
                    new ByteArrayInputStream(bytes(pos+22,n).array())))){
                in.readFully(data);
            }
            int[] colors=new int[width*height];
            for(int y=0;y<height;y++)for(int x=0;x<width;x++){
                int offset=2*(y*stride+x);
                int v=(data[offset]&255)|((data[offset+1]&255)<<8);
                if(format==1){
                    colors[y*width+x]=((v&15)*17<<24)|((v>>12)*17<<16)|
                        (((v>>8)&15)*17<<8)|((v>>4)&15)*17;
                }else{
                    colors[y*width+x]=0xff000000|((v>>11)*255/31<<16)|
                        (((v>>5)&63)*255/63<<8)|(v&31)*255/31;
                }
            }
            if(id==12957||id==12959){
                // Refreshed's slot buttons have an eight-pixel dither pattern.
                // Repeat a clean section at its native pitch between the caps.
                for(int row=0;row<height;row++){
                    int left=row*width;
                    for(int col=48;col<width-42;col++)
                        colors[left+col]=colors[left+40+(col&7)];
                }
            }
            return Bitmap.createBitmap(colors,width,height,Bitmap.Config.ARGB_8888);
        }
    }
}
