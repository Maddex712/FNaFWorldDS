package dev.wiids.world.refreshed;

import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.content.res.loader.ResourcesLoader;
import android.content.res.loader.ResourcesProvider;
import android.os.ParcelFileDescriptor;
import dalvik.system.PathClassLoader;
import java.io.*;
import java.security.MessageDigest;
import java.util.Locale;

/** Run only the exact local Android release. All original files stay in its install. */
public final class Host extends Application {
    static ClassLoader game;
    static String error;
    @Override public void onCreate() {
        super.onCreate();
        try {
            ApplicationInfo target=getPackageManager().getApplicationInfo("com.refreshed.androidport",0);
            File apk=new File(target.sourceDir);
            MessageDigest md=MessageDigest.getInstance("SHA-256");
            try(InputStream input=new FileInputStream(apk)){
                byte[] b=new byte[262144];
                for(int n;(n=input.read(b))>0;)md.update(b,0,n);
            }
            StringBuilder hash=new StringBuilder();
            for(byte b:md.digest())hash.append(String.format(Locale.ROOT,"%02x",b&255));
            if(!hash.toString().equals("aaca292238582971ab102464c7f872984d5a73a8e383c47ab0fed09332b61711"))
                throw new IOException("Wrong game build");
            try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(apk,ParcelFileDescriptor.MODE_READ_ONLY)){
                ResourcesLoader loader=new ResourcesLoader();
                loader.addProvider(ResourcesProvider.loadFromApk(fd));
                getResources().addLoaders(loader);
            }
            game=new PathClassLoader(target.sourceDir+":"+getApplicationInfo().sourceDir,
                    target.nativeLibraryDir, getClassLoader().getParent());
        } catch(Exception e) {
            error="Install FNaF World Refreshed 1.6.1 for Android first.";
            android.util.Log.e("WorldDual","dependency",e);
        }
    }
}
