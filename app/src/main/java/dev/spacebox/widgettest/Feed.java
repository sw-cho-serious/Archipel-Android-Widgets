package dev.spacebox.widgettest;

import java.net.URI;
import java.util.Iterator;
import java.util.Locale;
import org.json.*;

final class Feed {
    static void location(JSONObject refresh,String lat,String lon)throws JSONException {
        String original=refresh.getString("url");
        String point="latitude="+lat+"&longitude="+lon;
        refresh.put("url",original.replace("latitude=23.7094&longitude=120.5433",point)
                .replace("timezone=Asia%2FTaipei","timezone=auto"));
    }

    static void validate(JSONObject f) throws JSONException {
        URI uri;
        try { uri=URI.create(f.getString("url")); }
        catch(IllegalArgumentException e){throw new JSONException("網址格式錯誤");}
        String host=uri.getHost();
        Card.require("https".equals(uri.getScheme()) && host!=null && host.matches("[A-Za-z0-9.-]+[.][A-Za-z]{2,}")
                && !host.toLowerCase(Locale.ROOT).endsWith(".local") && uri.getUserInfo()==null && uri.getFragment()==null
                && (uri.getPort()==-1 || uri.getPort()==443),"請使用公開的 HTTPS API");
        Card.require(f.length()==3 && f.get("minutes") instanceof Integer,"refresh 需提供 url、整數 minutes、fields");
        int min=f.getInt("minutes");
        Card.require(min>=15 && min<=10080,"更新週期為 15 至 10080 分鐘");
        JSONObject map=f.getJSONObject("fields");
        Card.require(map.length()>0 && map.length()<=40,"需要 1 至 40 筆欄位對應");
        Iterator<String> keys=map.keys();
        while(keys.hasNext()){
            String k=keys.next();
            Card.require(k.matches("[A-Za-z0-9_]{1,48}") && map.get(k) instanceof String && map.getString(k).matches("[A-Za-z0-9_-]+(\\.[A-Za-z0-9_-]+){0,11}"),"欄位名稱或路徑錯誤");
        }
    }

    static JSONObject merge(JSONObject defaults,JSONObject feed,JSONObject response,boolean weather) throws JSONException {
        JSONObject data=new JSONObject(defaults.toString());
        JSONObject fields=feed.getJSONObject("fields");
        Iterator<String> it=fields.keys();
        while(it.hasNext()){
            String k=it.next();
            Object value=response;
            for(String token:fields.getString(k).split("\\.")) {
                if(value instanceof JSONObject) value=((JSONObject)value).get(token);
                else if(value instanceof JSONArray && token.matches("[0-9]{1,5}")) value=((JSONArray)value).get(Integer.parseInt(token));
                else throw new JSONException("找不到 "+k);
            }
            Card.require(value!=JSONObject.NULL,"空值 "+k);
            data.put(k,value);
        }
        if(weather){
            JSONObject current=response.getJSONObject("current");
            if(current.has("relative_humidity_2m")||current.has("precipitation")){
                double humidity=current.getDouble("relative_humidity_2m"),precip=current.getDouble("precipitation");
                Card.require(humidity>=0&&humidity<=100&&precip>=0,"無效的斗六天氣");
                data.put("worldHumidity",humidity).put("worldPrecip",precip);
            }
            normalizeWeather(data);
        }
        Card.require(data.toString().length()<131072,"回應資料過大");
        return data;
    }

    private static String sky(int code){
        if(code==0)return "晴朗";
        if(code==1)return "晴時多雲";
        if(code==2)return "多雲";
        if(code==3)return "陰天";
        if(code<=48)return "有霧";
        if(code<=57)return "毛毛雨";
        if(code<=67)return "有雨";
        if(code<=77)return "降雪";
        if(code<=82)return "陣雨";
        if(code<=86)return "陣雪";
        return "雷雨";
    }

    private static void normalizeWeather(JSONObject d) throws JSONException {
        JSONObject h=d.getJSONObject("hours"),days=d.getJSONObject("days");
        String now=d.getString("now");
        Card.require(now.matches("\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d"),"時間錯誤");
        int start=-1;
        for(int i=0;i<h.getJSONArray("time").length();i++){
            if(h.getJSONArray("time").getString(i).startsWith(now.substring(0,13)+":")){start=i;break;}
        }
        Card.require(start>=0 && days.getJSONArray("time").getString(0).equals(now.substring(0,10)),"預報日期錯誤");
        JSONArray hours=new JSONArray(),forecast=new JSONArray();
        for(int i=start;i<start+24;i++) {
            hours.put(new JSONObject().put("time",h.getJSONArray("time").getString(i).substring(11,16))
                    .put("temp",h.getJSONArray("temperature_2m").getDouble(i))
                    .put("rain",h.getJSONArray("precipitation_probability").getInt(i)));
        }
        for(int i=0;i<10;i++) {
            String date=days.getJSONArray("time").getString(i).substring(5).replace('-','/');
            String name=sky(days.getJSONArray("weather_code").getInt(i));
            long lo=Math.round(days.getJSONArray("temperature_2m_min").getDouble(i));
            long hi=Math.round(days.getJSONArray("temperature_2m_max").getDouble(i));
            int rain=days.getJSONArray("precipitation_probability_max").getInt(i);
            forecast.put(new JSONObject().put("date",date).put("sky",name).put("low",lo).put("high",hi).put("rain",rain));
            if(i==0) d.put("range",lo+"–"+hi+"°").put("rain",rain);
            else if(i<=4)d.put("day"+i,date+"  "+(name.length()>3?"多雲":name)+"  "+lo+"–"+hi+"°");
        }
        double temp=d.getDouble("temperature");
        int rain=d.getInt("rain");
        d.put("hours",hours).put("days",forecast).put("ready",true)
            .put("sky",sky(d.getInt("code"))).put("temp",String.format(Locale.US,"%.1f",temp))
            .put("feel",Math.round(d.getDouble("feels")))
            .put("summary",rain>=50?"今天出門記得帶傘。":temp>=30?"天氣炎熱，多補水。":temp<18?"早晚偏涼，帶件外套。":"今天降雨機率低。");
    }
}
