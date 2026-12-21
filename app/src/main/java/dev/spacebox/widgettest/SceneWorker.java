package dev.spacebox.widgettest;

import android.content.Context;
import androidx.work.*;
import java.util.Calendar;
import java.util.concurrent.TimeUnit;

/** Repaint from cache even if the scene has no feed or the device is offline. */
public final class SceneWorker extends Worker {
    public SceneWorker(Context context,WorkerParameters params){super(context,params);}
    static void schedule(Context c,Card card){
        WorkManager work=WorkManager.getInstance(c);
        String name="scene-clock-"+card.id;
        if(card.sceneData==null){
            if(Live.cache(c).contains(name)){
                work.cancelUniqueWork(name);
                Live.cache(c).edit().remove(name).apply();
            }
            return;
        }
        Calendar now=Calendar.getInstance();
        long delay=3600000L-(now.get(Calendar.MINUTE)*60000+now.get(Calendar.SECOND)*1000+now.get(Calendar.MILLISECOND));
        PeriodicWorkRequest tick=new PeriodicWorkRequest.Builder(SceneWorker.class,1,TimeUnit.HOURS)
                .setInitialDelay(delay,TimeUnit.MILLISECONDS).setInputData(Live.input(card.id)).build();
        work.enqueueUniquePeriodicWork(name,ExistingPeriodicWorkPolicy.KEEP,tick);
        Live.cache(c).edit().putBoolean(name,true).apply();
    }
    @Override public Result doWork(){
        Context c=getApplicationContext();
        String room=getInputData().getString("room");
        if(room!=null && Live.active(c,room) && Live.cache(c).getBoolean("scene-clock-"+room,false))
            SpaceWidget.refresh(c,new Rooms(c),room);
        return Result.success();
    }
}
