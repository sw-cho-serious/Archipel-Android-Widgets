package dev.spacebox.widgettest;

import java.text.*;
import java.util.*;
import org.json.*;

/** Transient inputs to local scene rendering. Never written to a work or its WebView. */
final class World {
    static final String[] KEYS={"_battery","_charging","_rain","_temperature","_humidity","_weather_at",
            "_weather_age_minutes","_weather_stale","_weekend","_holiday","_holiday_known","_seed","_age_minutes","_event_active"};
    static boolean weather(String config){
        return config.contains("_weather_")||config.contains("_temperature")||config.contains("_humidity")||config.contains("_rain");
    }
    static long epoch(Object value){
        if(value instanceof Number){
            long n=((Number)value).longValue();
            return n>0&&n<10000000000L?n*1000:n;
        }
        if(!(value instanceof String))return -1;
        String s=((String)value).trim();
        if(s.matches("[0-9]{10}|[0-9]{13}"))return epoch(Long.valueOf(s));
        s=s.replace(' ','T').replaceAll("Z$","+0000").replaceAll("([+-][0-9]{2}):([0-9]{2})$","$1$2")
            .replaceAll("(T[0-9]{2}:[0-9]{2}:[0-9]{2})[.][0-9]+","$1");
        if(!s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}(:[0-9]{2})?([+-][0-9]{4})?"))return -1;
        String pattern="yyyy-MM-dd'T'HH:mm"+(s.length()>16&&s.charAt(16)==':'?":ss":"")
                +(s.matches(".*[+-][0-9]{4}$")?"Z":"");
        SimpleDateFormat fmt=new SimpleDateFormat(pattern,Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("Asia/Taipei"));fmt.setLenient(false);
        try{return fmt.parse(s).getTime();}catch(ParseException ex){return -1;}
    }
    static JSONObject apply(JSONObject raw,String id,Calendar now,Integer level,Boolean charging,
                            JSONObject weather,long fetched,boolean failed)throws JSONException{
        JSONObject out=new JSONObject(raw.toString());
        for(String key:KEYS)out.remove(key);
        int year=now.get(Calendar.YEAR),day=now.get(Calendar.DAY_OF_YEAR),dow=now.get(Calendar.DAY_OF_WEEK);
        Boolean holiday=TaiwanDays.off(year,day);
        long ms=now.getTimeInMillis();
        long h=(id+":"+year+":"+day).hashCode();
        h^=h>>>16;h*=0x45d9f3b;h^=h>>>16;
        out.put("_seed",(int)((h&0x7fffffff)%10000)).put("_weekend",dow==Calendar.SUNDAY||dow==Calendar.SATURDAY)
                .put("_holiday_known",holiday!=null).put("_holiday",holiday);
        if(level!=null&&level>=0&&level<=100)out.put("_battery",level);
        if(charging!=null)out.put("_charging",charging);
        boolean stale=true;
        if(fetched>0&&weather!=null){
            long age=Math.max(0,ms-fetched)/60000;
            stale=failed||age>=90||fetched>ms||!weather.has("worldHumidity")||!weather.has("worldPrecip");
            out.put("_weather_at",fetched).put("_weather_age_minutes",age);
            if(weather.opt("temperature") instanceof Number)out.put("_temperature",weather.getDouble("temperature"));
            if(weather.opt("worldHumidity") instanceof Number)out.put("_humidity",weather.getDouble("worldHumidity"));
            if(weather.opt("worldPrecip") instanceof Number)out.put("_rain",weather.getDouble("worldPrecip")>0);
        }
        out.put("_weather_stale",stale);
        long updated=epoch(raw.opt("updated_at"));
        Object limit=raw.opt("event_ttl_minutes");
        long ttl=limit instanceof Number?((Number)limit).longValue():60;
        boolean valid=updated>0&&updated<=ms;
        if(valid)out.put("_age_minutes",(ms-updated)/60000);
        out.put("_event_active",valid&&ttl>0&&ttl<=10080&&(ms-updated)/60000<ttl);
        return out;
    }
}
