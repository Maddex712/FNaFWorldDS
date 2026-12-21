package com.driftdroid.android.dualscreen;

import android.app.Activity;

import android.util.AtomicFile;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.Toast;
import java.io.*;

import java.util.WeakHashMap;
import org.json.JSONArray;
import org.json.JSONObject;

/** Physical controller layout before the game's own action bindings.
 * A game can follow the shared selection or keep its own independent collection.
 * Android Back and system buttons always retain their original behavior. */
public final class PadProfiles {
    private static final int[] CODES={96,97,99,100,102,103,104,105,106,107,108,109,19,20,21,22};
    private static final String[] LABELS={"A","B","X","Y","L","R","ZL","ZR","L3","R3","Start","Select","Up","Down","Left","Right"};
    private static final String[] AXES={"Swap sticks","Invert left X","Invert left Y","Invert right X","Invert right Y","Swap triggers"};
    private static final int[] MOTION={0,1,11,14,17,18,23,22};
    private static final WeakHashMap<Activity,PadProfiles> active=new WeakHashMap<>();
    private final AtomicFile file;
    private final String id;
    private JSONObject data;
    private boolean damaged;
    private int[] keys=CODES;
    private int flags;
    public interface NativePad { void setLayout(int[] codes,int flags); }
    private PadProfiles(Activity a,String game) {
        id=game;
        file=new AtomicFile(new File(a.getApplicationContext().getFilesDir(),"wiids-pad-v1.json"));
        try { data=new JSONObject(new String(file.readFully(),java.nio.charset.StandardCharsets.UTF_8)); }
        catch (FileNotFoundException e){data=new JSONObject();}
        catch(Exception e){data=new JSONObject();damaged=true;}
        load();
    }
    public static void bind(Activity a,String id){
        PadProfiles p=new PadProfiles(a,id);
        active.put(a,p);
        p.publish(a);
    }
    private void publish(Activity a){
        if(a instanceof NativePad)((NativePad)a).setLayout(keys.clone(),flags);
    }
    private String scope(){return data.has(id)?id:"all";}
    private JSONObject group(String scope){
        JSONObject g=data.optJSONObject(scope);
        return g==null?new JSONObject():g;
    }
    private JSONArray custom(String scope){
        JSONArray list=group(scope).optJSONArray("custom");
        return list!=null?list:new JSONArray();
    }
    private int index(){
        int i=group(scope()).optInt("index",0);
        return i<0||i>=custom(scope()).length()+2?0:i;
    }
    private JSONObject current(){
        int i=index();
        return i<2?null:custom(scope()).optJSONObject(i-2);
    }
    private void load(){
        int i=index();
        keys=CODES.clone();
        flags=0;
        if(i==1){keys[0]=97;keys[1]=96;keys[2]=100;keys[3]=99;}
        JSONObject c=current();
        if(c!=null){
            flags=c.optInt("flags",0)&63;
            JSONArray m=c.optJSONArray("map");
            if(m!=null)for(int n=0;n<keys.length;n++){
                int v=m.optInt(n,keys[n]);
                if(slot(v)>=0)keys[n]=v;
            }
        }
    }
    private static int slot(int code){
        for(int i=0;i<CODES.length;i++)if(code==CODES[i])return i;
        return -1;
    }
    public static KeyEvent key(Activity a,KeyEvent k){
        PadProfiles p=active.get(a);
        if(p==null||(!k.isFromSource(InputDevice.SOURCE_GAMEPAD)&&!k.isFromSource(InputDevice.SOURCE_JOYSTICK)
                && !k.isFromSource(InputDevice.SOURCE_DPAD)))return k;
        int i=slot(k.getKeyCode());
        if(i<0||p.keys[i]==k.getKeyCode())return k;
        return new KeyEvent(k.getDownTime(),k.getEventTime(),k.getAction(),p.keys[i],k.getRepeatCount(),
                k.getMetaState(),k.getDeviceId(),k.getScanCode(),k.getFlags(),k.getSource());
    }
    public static MotionEvent motion(Activity a,MotionEvent e){
        PadProfiles p=active.get(a);
        if(p==null||p.flags==0||!e.isFromSource(InputDevice.SOURCE_JOYSTICK)||e.getPointerCount()!=1)return e;
        MotionEvent.PointerProperties prop=new MotionEvent.PointerProperties();
        MotionEvent.PointerCoords c=new MotionEvent.PointerCoords();
        e.getPointerProperties(0,prop);e.getPointerCoords(0,c);
        for(int i=0;i<MOTION.length;i++){
            int src=i;
            if(i<4 && (p.flags&1)!=0)src=i^2;
            if(i>=4 && (p.flags&32)!=0)src=i^1;
            float value=e.getAxisValue(MOTION[src]);
            if(i<4&&(p.flags&(2<<i))!=0)value=-value;
            c.setAxisValue(MOTION[i],value);
        }
        return MotionEvent.obtain(e.getDownTime(),e.getEventTime(),e.getAction(),1,
                new MotionEvent.PointerProperties[]{prop},new MotionEvent.PointerCoords[]{c},
                e.getMetaState(),e.getButtonState(),e.getXPrecision(),e.getYPrecision(),e.getDeviceId(),
                e.getEdgeFlags(),e.getSource(),e.getFlags());
    }
    private interface Change { void apply() throws Exception; }
    private void commit(Activity a,Change change){
        if(damaged){Toast.makeText(a,"Could not read controller profiles",Toast.LENGTH_SHORT).show();return;}
        String old=data.toString();
        FileOutputStream out=null;
        try{
            change.apply();
            out=file.startWrite();
            out.write(data.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            file.finishWrite(out);out=null;
            load();publish(a);
        }catch(Exception ex){
            if(out!=null)file.failWrite(out);
            try{data=new JSONObject(old);load();}catch(Exception e){damaged=true;}
            Toast.makeText(a,"Could not save controller layout",Toast.LENGTH_SHORT).show();
        }
    }
    private String name(){
        return index()==0?"Nintendo":index()==1?"Xbox":current().optString("name","Custom");
    }
    private void select(int i)throws Exception{
        String scope=scope();
        data.put(scope,group(scope).put("index",i));
    }
    private void duplicate()throws Exception{
        String scope=scope();
        JSONArray list=custom(scope);
        java.util.HashSet<String> taken=new java.util.HashSet<>();
        for(int i=0;i<list.length();i++)taken.add(list.getJSONObject(i).optString("name",""));
        int n=1;
        while(taken.contains("Custom "+n))n++;
        list.put(new JSONObject().put("name","Custom "+n).put("map",new JSONArray(keys)).put("flags",flags));
        data.put(scope,group(scope).put("custom",list).put("index",list.length()+1));
    }
    private void rename(Activity a,com.refreshed.androidport.RefreshedPause menu,Runnable back){
        android.widget.EditText field=new android.widget.EditText(a);
        field.setSingleLine(true);
        field.setText(name());field.selectAll();
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(16)});
        new android.app.AlertDialog.Builder(a).setTitle("Name this profile").setView(field)
                .setNegativeButton("Cancel",null).setPositiveButton("Save",(d,which)->{
                    String text=field.getText().toString().trim();
                    if(!text.isEmpty())commit(a,()->current().put("name",text));
                    home(a,menu,back);
                }).show();
    }
    private void home(Activity a,com.refreshed.androidport.RefreshedPause menu,Runnable back){ home(a,menu,back,0); }
    private void home(Activity a,com.refreshed.androidport.RefreshedPause menu,Runnable back,int focus){
        Runnable here=()->home(a,menu,back);
        com.refreshed.androidport.RefreshedPause.Page page=new com.refreshed.androidport.RefreshedPause.Page("Profiles").back(back).focus(focus);
        page.row("Profile set",()->scope().equals("all")?"Main":"Alternate",step->{
            commit(a,()->{
                if(scope().equals("all")){
                    JSONObject local=data.optJSONObject("saved-"+id);
                    data.put(id,local!=null?local:new JSONObject(group("all").toString()));
                }else{
                    data.put("saved-"+id,group(id));
                    data.remove(id);
                }
            });here.run();
        });
        page.row("Layout",this::name,step->{
            commit(a,()->select(Math.floorMod(index()+step,2+custom(scope()).length())));
            home(a,menu,back,1);
        });
        page.note(scope().equals("all")?"Copy a layout to edit buttons and sticks.":
                "Your alternate layouts are kept when you switch back to Main.");
        page.key("Copy","save",()->{commit(a,this::duplicate);if(current()!=null)editor(a,menu,here,0);});
        if(current()!=null){
            page.key("Edit","pad",()->editor(a,menu,here,0));
            page.key("More","gear",()->{
                Runnable cancel=()->home(a,menu,back);
                menu.show(new com.refreshed.androidport.RefreshedPause.Page("Manage layout").back(cancel)
                        .note(name()+(scope().equals("all")?" • Main":" • Alternate"))
                        .key("Rename","gear",()->rename(a,menu,back))
                        .key("Remove","exit",()->{
                            int position=index()-2;
                            String groupId=scope();
                            menu.show(new com.refreshed.androidport.RefreshedPause.Page("Remove layout?").back(cancel)
                                .note("Remove "+name()+" and use Nintendo for "+
                                      ("all".equals(groupId)?"the main set?":"the alternate set?"))
                                .key("Cancel","back",cancel)
                                .key("Remove","exit",()->{
                                    if(position>=0 && groupId.equals(scope()) && position==index()-2)
                                        commit(a,()->{
                                            custom(groupId).remove(position);
                                            select(0);
                                        });
                                    cancel.run();
                                }));
                        })
                        .key("Back","back",cancel));
            });
        }else page.key("View","pad",()->editor(a,menu,here,0));
        menu.show(page.key("Back","back",back));
    }
    private void editor(Activity a,com.refreshed.androidport.RefreshedPause menu,Runnable back,int start){
        String[] titles={"Face buttons","Shoulders","Sticks and menu","D-pad","Stick axes","Stick and triggers"};
        com.refreshed.androidport.RefreshedPause.Page page=new com.refreshed.androidport.RefreshedPause.Page(titles[start/4]).back(back);
        for(int i=start;i<Math.min(start+4,CODES.length+AXES.length);i++){
            final int at=i;
            if(i<CODES.length){
                page.row(LABELS[i],()->LABELS[slot(keys[at])],current()==null?null:step->{
                    // Swap the other binding so no button quietly becomes unreachable.
                    commit(a,()->{
                        int target=CODES[Math.floorMod(slot(keys[at])+step,CODES.length)];
                        int[] changed=keys.clone();
                        for(int j=0;j<changed.length;j++)if(keys[j]==target)changed[j]=keys[at];
                        changed[at]=target;
                        current().put("map",new JSONArray(changed));
                    });
                    menu.refresh();
                });
            }else{
                int mask=1<<(i-CODES.length);
                page.row(AXES[i-CODES.length],()->(flags&mask)!=0?"On":"Off",current()==null?null:step->{
                    commit(a,()->current().put("flags",flags^mask));menu.refresh();
                });
            }
        }
        page.key("Next","play",()->editor(a,menu,back,(start+4)%24));
        if(current()!=null)page.key("Reset","gear",()->{
            Runnable cancel=()->editor(a,menu,back,start);
            menu.show(new com.refreshed.androidport.RefreshedPause.Page("Reset layout?").back(cancel)
                    .note("Restore Nintendo buttons and sticks in "+name()+"?")
                    .key("Cancel","back",cancel)
                    .key("Reset","gear",()->{
                        commit(a,()->current().put("map",new JSONArray(CODES)).put("flags",0));cancel.run();
                    }));
        });
        menu.show(page.key("Back","back",back));
    }
    public static void open(Activity a,String id,com.refreshed.androidport.RefreshedPause menu,Runnable back){
        PadProfiles p=active.get(a);
        if(p==null||!p.id.equals(id)){bind(a,id);p=active.get(a);}
        p.home(a,menu,back);
    }
}
