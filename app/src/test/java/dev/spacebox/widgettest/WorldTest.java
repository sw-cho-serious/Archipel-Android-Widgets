package dev.spacebox.widgettest;

import org.junit.Test;
import static org.junit.Assert.*;
import org.json.*;
import java.util.*;
import java.nio.file.*;

public class WorldTest {
    Calendar time(int year,int month,int day){
        Calendar t=Calendar.getInstance(TimeZone.getTimeZone("Asia/Taipei"));
        t.clear();t.set(year,month-1,day,12,0);return t;
    }
    JSONObject local(Calendar t,String id)throws Exception{
        return World.apply(new JSONObject(),id,t,null,null,null,0,false);
    }
    @Test public void taiwanWorkday()throws Exception{
        JSONObject sat=local(time(2025,2,8),"a");
        assertTrue(sat.getBoolean("_weekend"));assertFalse(sat.getBoolean("_holiday"));
        assertTrue(local(time(2026,1,1),"a").getBoolean("_holiday"));
        assertTrue(local(time(2027,1,1),"a").getBoolean("_holiday"));
        assertFalse(local(time(2028,1,1),"a").has("_holiday"));
    }
    @Test public void perIsland()throws Exception{
        Calendar t=time(2026,12,20);
        int s=local(t,"port").getInt("_seed");
        assertEquals(s,local(t,"port").getInt("_seed"));
        assertNotEquals(s,local(t,"forest").getInt("_seed"));
        t.add(Calendar.DATE,1);assertNotEquals(s,local(t,"port").getInt("_seed"));
    }
    @Test public void expiry()throws Exception{
        Calendar t=time(2026,12,20);
        JSONObject raw=new JSONObject().put("updated_at","2026-12-20T11:45:00+08:00").put("event_ttl_minutes",16);
        JSONObject d=World.apply(raw,"a",t,14,true,null,0,false);
        assertEquals(15,d.getLong("_age_minutes"));assertTrue(d.getBoolean("_event_active"));
        assertEquals(14,d.getInt("_battery"));assertTrue(d.getBoolean("_charging"));
        assertEquals(2,raw.length());
        t.add(Calendar.MINUTE,1);
        assertFalse(World.apply(raw,"a",t,null,null,null,0,false).getBoolean("_event_active"));
        assertEquals(World.epoch("2026-12-20T03:45:00.000Z"),World.epoch("2026-12-20 11:45"));
        assertEquals(-1,World.epoch("bad"));
        assertFalse(local(t,"foo").has("_age_minutes"));
    }
    @Test public void sharedWeather()throws Exception{
        Calendar t=time(2026,12,20);
        JSONObject raw=new JSONObject().put("_battery",100).put("_rain",false);
        JSONObject w=new JSONObject().put("temperature",19).put("worldPrecip",0.2).put("worldHumidity",92);
        JSONObject d=World.apply(raw,"a",t,null,null,w,t.getTimeInMillis()-60000,true);
        assertFalse(d.has("_battery"));assertTrue(d.getBoolean("_rain"));
        assertEquals(92,d.getInt("_humidity"));assertEquals(19,d.getInt("_temperature"));
        assertTrue(d.getBoolean("_weather_stale"));assertEquals(1,d.getInt("_weather_age_minutes"));
        assertFalse(local(t,"a").has("_rain"));
        assertFalse(World.apply(raw,"a",t,null,null,w,t.getTimeInMillis(),false).getBoolean("_weather_stale"));
    }
    @Test public void weatherMapping()throws Exception{
        JSONObject cfg=new JSONObject(new String(Files.readAllBytes(Paths.get("src/main/assets/weather/widget.json")),"UTF-8"));
        JSONObject r=Pack.json(new Scanner(getClass().getResourceAsStream("/douliu.json"),"UTF-8").useDelimiter("\\A").next());
        r.getJSONObject("current").put("relative_humidity_2m",85).put("precipitation",0.12);
        JSONObject d=Feed.merge(new JSONObject(),cfg.getJSONObject("refresh"),r,true);
        assertEquals(85,d.getInt("worldHumidity"));assertEquals(.12,d.getDouble("worldPrecip"),.001);
    }
    @Test public void example()throws Exception{
        byte[] b=Files.readAllBytes(Paths.get("../examples/world_beacon.json"));
        Pack p=Pack.parse(new java.io.ByteArrayInputStream(Pack.normalize(b)));
        assertTrue(p.card.worldWeather);
        JSONObject local=World.apply(p.data,p.card.id,time(2026,12,20),92,true,null,0,false);
        Card card=new Card(p.config,local);
        assertEquals(92,card.layers.values.getInt("_battery"));
        assertTrue(card.status.contains("92"));
    }
}
