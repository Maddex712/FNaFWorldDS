package Banks;

import Application.CRunApp;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.util.HashMap;

/** Refreshed shares a pool across frames. Only its own listener completes a load. */
public final class RecoveringSounds {
    private CRunApp game;
    private final Handler main=new Handler(Looper.getMainLooper());
    private SoundPool current;
    private final HashMap<Integer,Integer> attempts=new HashMap<>();
    private final HashMap<Integer,Integer> replacements=new HashMap<>();
    private int finished,retried;
    private SoundPool getSoundPool(){
        return game.soundPlayer.soundPoolSound.getSoundPool();
    }
    public void install(CRunApp app){
        if(app.soundPlayer==null||app.soundPlayer.soundPoolSound==null)return;
        game=app;
        if(current==getSoundPool())return;
        main.removeCallbacksAndMessages(null);
        current=getSoundPool();
        if(current==null)return;
        replacements.clear();attempts.clear();
        Log.i("WorldAudio","Watching original pool");
        SoundPool.OnLoadCompleteListener original=new SoundPoolSounds$1(game.soundPlayer.soundPoolSound);
        current.setOnLoadCompleteListener((pool,id,status)->{
            if(pool!=getSoundPool())return;
            if(status==0||!CRunApp.WAIT4ALL){
                original.onLoadComplete(pool,id,status);
                Integer recovered=replacements.remove(id);
                if(status==0){
                    finished++;
                    if(recovered!=null){
                        attempts.remove(recovered);
                        Log.i("WorldAudio","Recovered handle="+recovered+" id="+id);
                    }
                    if(CRunApp.allSoundsPreLoaded)Log.i("WorldAudio","Ready frame="+game.currentFrame+
                        " completed="+finished+" retries="+retried);
                }
                return;
            }
            CSoundBank bank=game.soundBank;
            if(bank==null||bank.handleToSoundID==null)return;
            for(int i=0;i<bank.handleToSoundID.length;i++){
                if(bank.handleToSoundID[i]!=id)continue;
                final int handle=i;
                int n=attempts.getOrDefault(handle,0)+1;
                attempts.put(handle,n);
                Log.w("WorldAudio","Decode failed handle="+handle+" id="+id+" status="+status+" attempt="+n);
                if(n<=4)main.postDelayed(()->retry(pool,bank,handle,id),65L<<(n-1));
                return;
            }
        });
    }
    private void retry(SoundPool pool,CSoundBank bank,int handle,int id){
        if(pool!=getSoundPool()||game.soundBank!=bank||bank.sounds==null||
           handle>=bank.sounds.length||bank.handleToSoundID[handle]!=id)return;
        CSound sound=bank.sounds[handle];
        if(sound==null||sound.soundID!=id)return;
        if(id>0)pool.unload(id);
        // The original method updates both its internal handle map and CSound.
        // Preserve the pending count. Success for the replacement consumes it once.
        int replacement=sound.load((short)handle,1);
        bank.handleToSoundID[handle]=replacement;
        replacements.remove(id);
        if(replacement>0)replacements.put(replacement,handle);
        else {
            int n=attempts.getOrDefault(handle,1)+1;
            attempts.put(handle,n);
            if(n<=4)main.postDelayed(()->retry(pool,bank,handle,replacement),65L<<(n-1));
            else Log.e("WorldAudio","Load rejected for handle="+handle);
        }
        retried++;
        Log.i("WorldAudio","Reloaded handle="+handle+" id="+id+" replacement="+replacement);
    }
}
