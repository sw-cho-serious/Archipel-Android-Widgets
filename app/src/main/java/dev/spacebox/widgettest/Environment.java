package dev.spacebox.widgettest;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.os.BatteryManager;
import java.util.*;
import java.util.concurrent.TimeUnit;
import androidx.work.*;
import org.json.*;

final class Environment {
    static JSONObject local(Context c,JSONObject config,JSONObject original)throws JSONException{
        if(!"scene_card".equals(config.optString("template")))return original;
        Integer level=null;Boolean charging=null;
        try{
            Intent b=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(b!=null){
                int n=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
                if(n>=0&&scale>0)level=Math.round(n*100f/scale);
                int status=b.getIntExtra(BatteryManager.EXTRA_STATUS,0);
                if(status>BatteryManager.BATTERY_STATUS_UNKNOWN)
                    charging=status==BatteryManager.BATTERY_STATUS_CHARGING||
                      (status==BatteryManager.BATTERY_STATUS_FULL&&b.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)>0);
            }
        }catch(RuntimeException ignored){}
        SharedPreferences p=Live.cache(c);
        return World.apply(original,config.getString("id"),Calendar.getInstance(),level,charging,
                Live.data(c,"weather",null),p.getLong("weather.time",0),p.getBoolean("weather.failed",false));
    }
    static boolean needs(Context c,String key){
        return key!=null&&Live.cache(c).getBoolean("world."+key,false);
    }
    static Set<String> users(Context c){
        Set<String> result=new HashSet<>();
        for(int id:AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,SpaceWidget.class))){
            String key=SpaceWidget.bound(c,id);
            if(needs(c,key))result.add(key);
        }
        return result;
    }
    static void schedule(Context c,Card card){
        boolean old=needs(c,card.id);
        if(old==card.worldWeather&&!old)return;
        Live.cache(c).edit().putBoolean("world."+card.id,card.worldWeather).apply();
        if(!card.worldWeather){stop(c);return;}
        WorkManager.getInstance(c).enqueueUniquePeriodicWork("periodic-weather",ExistingPeriodicWorkPolicy.KEEP,
            new PeriodicWorkRequest.Builder(RefreshWorker.class,30,TimeUnit.MINUTES)
            .setInitialDelay(30,TimeUnit.MINUTES).setInputData(Live.input("weather")).build());
        if(!old&&(System.currentTimeMillis()-Live.cache(c).getLong("weather.time",0)>1800000||!Live.data(c,"weather",new JSONObject()).has("worldPrecip")))Live.now(c,"weather");
    }
    static void stop(Context c){
        if(!Live.active(c,"weather")&&users(c).isEmpty())WorkManager.getInstance(c).cancelUniqueWork("periodic-weather");
    }
}
