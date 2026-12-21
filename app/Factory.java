package dev.wiids.world.refreshed;
import android.app.*;
import android.content.Intent;
import android.os.Bundle;

public final class Factory extends AppComponentFactory {
    @Override public Activity instantiateActivity(ClassLoader cl,String name,Intent intent)
            throws InstantiationException,IllegalAccessException,ClassNotFoundException {
        if(!name.equals("com.refreshed.androidport.DualActivity"))return super.instantiateActivity(cl,name,intent);
        if(Host.game==null)return new Activity(){
            @Override public void onCreate(Bundle b){
                super.onCreate(b);
                new AlertDialog.Builder(this).setMessage(Host.error).setPositiveButton("Close",(d,w)->finish())
                    .setOnCancelListener(d->finish()).show();
            }
        };
        return super.instantiateActivity(Host.game,name,intent);
    }
}
