package dev.spacebox.widgettest;

import android.content.Context;
import androidx.work.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

public final class RefreshWorker extends Worker {
    public RefreshWorker(Context c, WorkerParameters params){super(c,params);}

    static JSONObject request(JSONObject f) throws Exception {
        Feed.validate(f);
        URL url=new URL(f.getString("url"));
        for(InetAddress a:InetAddress.getAllByName(url.getHost())){
            if(a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress()
                    || a.isSiteLocalAddress() || a.isMulticastAddress()
                    || (a instanceof Inet6Address && (a.getAddress()[0]&254)==252))
                throw new IOException("Public API required");
        }
        HttpsURLConnection conn=(HttpsURLConnection)url.openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(12000);
        conn.setUseCaches(false);
        conn.setRequestProperty("Accept","application/json");
        try {
            if(conn.getResponseCode()!=200) throw new IOException("HTTP "+conn.getResponseCode());
            try(InputStream in=conn.getInputStream()){
                return Pack.json(new String(Library.read(in),StandardCharsets.UTF_8));
            }
        } finally {conn.disconnect();}
    }

    // Serialize periodic and manual fetches; a replaced pack must never receive an old response.
    private static final Object LOCK=new Object();
    @Override public Result doWork(){
        synchronized(LOCK){
            Context c=getApplicationContext();
            String id=getInputData().getString("room");
            if(id==null || isStopped())return Result.failure();
            long generation=Live.cache(c).getLong(id+".generation",0);
            try {
                boolean weather=id.equals("weather");
                Pack pack=weather?null:Library.load(c,id);
                JSONObject cfg=weather?new JSONObject(Rooms.read(c,"weather/widget.json")):pack.config;
                JSONObject defaults=weather?new JSONObject(Rooms.read(c,"weather/data.json")):pack.data;
                if(!cfg.has("refresh"))return Result.success();
                Live.cache(c).edit().putLong(id+".busy",System.currentTimeMillis()).apply();
                if(!"scene_card".equals(cfg.optString("template")))SpaceWidget.refresh(c,new Rooms(c),id);
                JSONObject f=cfg.getJSONObject("refresh");
                if(weather)Archipel.forecast(c,cfg);
                JSONObject result=Feed.merge(defaults,f,request(f),weather);
                if(weather)Card.require(result.has("worldHumidity")&&result.has("worldPrecip"),"斗六氣象缺少濕度或降水資料");
                new Card(cfg,result);
                synchronized(Live.class){
                    if(generation!=Live.cache(c).getLong(id+".generation",0) || isStopped())return Result.success();
                    Live.cache(c).edit().putString(id+".data",result.toString())
                        .putLong(id+".time",System.currentTimeMillis()).putBoolean(id+".failed",false).apply();
                }
                return Result.success();
            } catch(Exception ex){
                if(generation==Live.cache(c).getLong(id+".generation",0))
                    Live.cache(c).edit().putBoolean(id+".failed",true).apply();
                return Result.failure();
            } finally {
                Live.cache(c).edit().remove(id+".busy").apply();
                Rooms rooms=new Rooms(c);
                SpaceWidget.refresh(c,rooms,id);
                if("weather".equals(id))for(String scene:Environment.users(c))SpaceWidget.refresh(c,rooms,scene);
            }
        }
    }
}
