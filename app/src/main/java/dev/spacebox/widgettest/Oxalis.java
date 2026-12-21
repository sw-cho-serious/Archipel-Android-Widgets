package dev.spacebox.widgettest;

import java.util.Calendar;
import java.util.Locale;
import org.json.JSONObject;

/** One immutable snapshot, using device-local wall time like the original HTML. */
final class Oxalis {
    static final String NAME="oxalis_weather_room";
    static final long NEW_MOON=947182440000L; // 2000-01-06 18:14 UTC
    static final double PERIOD=29.53058867;
    enum Sky { DAY, BLUE, NIGHT }
    final Sky sky;
    final int stems,flowers;
    final double fold,wind,fog,uv,illumination,age;
    final boolean raining,umbrella,rays;
    final String temp,weekday;

    private static double number(JSONObject d,String key,double fallback){
        double n=d.optDouble(key,fallback);
        return Double.isNaN(n)||Double.isInfinite(n)?fallback:n;
    }
    private static boolean rainCode(int code){
        switch(code){
            case 51:case 53:case 55:case 56:case 57:case 61:case 63:case 65:
            case 66:case 67:case 80:case 81:case 82:case 95:case 96:case 99:return true;
            default:return false;
        }
    }
    private static int clock(String iso){
        int start=iso.indexOf('T')+1;
        if(iso.length()<start+5)return -1;
        String time=iso.substring(start,start+5);
        if(!time.matches("([01][0-9]|2[0-3]):[0-5][0-9]"))return -1;
        return Integer.parseInt(time.substring(0,2))*60+Integer.parseInt(time.substring(3));
    }
    Oxalis(JSONObject data,Calendar local){
        stems=(local.get(Calendar.DAY_OF_WEEK)+5)%7+1;
        weekday="週"+"一二三四五六日".charAt(stems-1);
        flowers=stems==7?2:stems>=5?1:0;
        int minute=local.get(Calendar.HOUR_OF_DAY)*60+local.get(Calendar.MINUTE);
        int rise=clock(data.optString("sunrise")),set=clock(data.optString("sunset"));
        boolean solar=rise>=0 && set>rise;
        boolean day=solar?minute>=rise && minute<set:data.optInt("is_day",minute>=360&&minute<1080?1:0)==1;
        boolean twilight=set>=0 && Math.abs(minute-set)<=60;
        fold=minute<420 || minute>=1140?1:minute<1020?0:(minute-1020)/120.0;
        raining=number(data,"precipitation",0)>0 || rainCode(data.optInt("weather_code",0));
        sky=twilight?Sky.BLUE:day?Sky.DAY:Sky.NIGHT;
        wind=Math.max(0,Math.min(120,number(data,"wind_speed_10m",0)));
        double humidity=number(data,"humidity",0);
        fog=humidity<80?0:Math.min(.34,.04+(humidity-80)*.015);
        uv=Math.min(25,number(data,"uv_max",0));
        rays=sky==Sky.DAY && uv>=5;
        umbrella=number(data,"rain_prob_tomorrow",0)>=50;
        double days=(local.getTimeInMillis()-NEW_MOON)/86400000.0;
        age=days-Math.floor(days/PERIOD)*PERIOD;
        illumination=(1-Math.cos(2*Math.PI*age/PERIOD))/2;
        double t=number(data,"temperature_2m",Double.NaN);
        temp=Double.isNaN(t)?"—":String.format(Locale.US,"%.1f°",t);
    }

    String description(){
        return weekday+" · "+stems+" 支酢漿草 · "+flowers+" 朵花 · "+temp+
                (fold==0?" · 展葉":fold==1?" · 摺葉":" · 半收葉")+
                (raining?" · 雨":"")+(fog>0?" · 霧":"")+(umbrella?" · 明日帶傘":"")+
                (sky==Sky.DAY?(rays?" · 紫外線光芒":""):" · 月亮 "+Math.round(illumination*100)+"%");
    }
}
