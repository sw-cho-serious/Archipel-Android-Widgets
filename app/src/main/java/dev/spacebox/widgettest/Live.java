package dev.spacebox.widgettest;

import android.appwidget.*;
import android.content.*;
import androidx.work.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.json.*;

final class Live {
    static SharedPreferences cache(Context c){return c.getSharedPreferences("live",Context.MODE_PRIVATE);}
    static JSONObject data(Context c,String id,JSONObject fallback) {
        try {String raw=cache(c).getString(id+".data",null);return raw==null?fallback:new JSONObject(raw);}
        catch(JSONException ex){return fallback;}
    }
    static String status(Context c,String id){
        SharedPreferences p=cache(c);
        long last=p.getLong(id+".time",0);
        SimpleDateFormat clock=new SimpleDateFormat("MM/dd HH:mm",Locale.TAIWAN);
        
        String suffix=last==0?Lang.t("尚未更新"):clock.format(new Date(last));
        long fetching=p.getLong(id+".busy",0);
        if(fetching>0 && System.currentTimeMillis()-fetching<60000)return Lang.t("更新中 · ")+suffix;
        if(p.getBoolean(id+".failed",false)){
            android.net.ConnectivityManager cm=(android.net.ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);
            return (cm!=null && cm.getActiveNetwork()==null?Lang.t("離線 · "):Lang.t("更新失敗 · "))+suffix;
        }
        return last==0?suffix:Lang.t("更新 ")+suffix;
    }
    static synchronized void reset(Context c,String id){
        cache(c).edit().putLong(id+".generation",cache(c).getLong(id+".generation",0)+1).remove(id+".time").remove(id+".data").remove(id+".busy").remove(id+".failed").apply();
    }
    static Data input(String id){return new Data.Builder().putString("room",id).build();}
    static OneTimeWorkRequest immediate(String id){
        OneTimeWorkRequest.Builder b=new OneTimeWorkRequest.Builder(RefreshWorker.class).setInputData(input(id));
        if(android.os.Build.VERSION.SDK_INT>=31)b.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST);
        return b.build();
    }
    static void now(Context c,String id){
        WorkManager.getInstance(c).enqueueUniqueWork("now-"+id+"-"+cache(c).getLong(id+".generation",0),ExistingWorkPolicy.KEEP,
                immediate(id));
    }
    static void schedule(Context c,Card card,boolean initial){
        SceneWorker.schedule(c,card);
        Environment.schedule(c,card);
        WorkManager work=WorkManager.getInstance(c);
        if(card.refresh==null){
            work.cancelUniqueWork("periodic-"+card.id);
            return;
        }
        int minutes=card.refresh.optInt("minutes");
        PeriodicWorkRequest job=new PeriodicWorkRequest.Builder(RefreshWorker.class,minutes,TimeUnit.MINUTES)
                .setInitialDelay(minutes,TimeUnit.MINUTES).setInputData(input(card.id)).build();
        work.enqueueUniquePeriodicWork("periodic-"+card.id,ExistingPeriodicWorkPolicy.UPDATE,job);
        if(initial)now(c,card.id);
    }
    static boolean active(Context c,String key){
        int[] ids=AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,SpaceWidget.class));
        for(int id:ids) if(key.equals(SpaceWidget.bound(c,id)))return true;
        return false;
    }
    static void stopUnused(Context c,String key){
        if(key!=null && !active(c,key)){
            if(!key.equals("weather"))WorkManager.getInstance(c).cancelUniqueWork("periodic-"+key);
            if(key.equals("weather")||Environment.needs(c,key)){
                cache(c).edit().remove("world."+key).apply();
                Environment.stop(c);
            }
            if(cache(c).contains("scene-clock-"+key)){
                WorkManager.getInstance(c).cancelUniqueWork("scene-clock-"+key);
                cache(c).edit().remove("scene-clock-"+key).apply();
            }
        }
    }
}
