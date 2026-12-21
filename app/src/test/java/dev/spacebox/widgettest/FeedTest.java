package dev.spacebox.widgettest;

import java.io.*;
import java.nio.file.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class FeedTest {
    private JSONObject asset(String name) throws Exception {
        return Pack.json(new String(Files.readAllBytes(Paths.get("src/main/assets/weather/"+name+".json")),"UTF-8"));
    }
    @Test public void midnightWeather() throws Exception {
        String raw=new java.util.Scanner(getClass().getResourceAsStream("/douliu.json"),"UTF-8").useDelimiter("\\A").next();
        JSONObject config=asset("widget"),defaults=asset("data"),response=Pack.json(raw);
        assertEquals("—°",new Card(config,defaults).lines[0]);
        JSONObject mapped=Feed.merge(defaults,config.getJSONObject("refresh"),response,true);
        assertEquals("16.1°",new Card(config,mapped).lines[0]);
        assertEquals(24,mapped.getJSONArray("hours").length());
        assertEquals("00:00",mapped.getJSONArray("hours").getJSONObject(1).getString("time"));
        assertEquals(10,mapped.getJSONArray("days").length());
        assertTrue(mapped.getString("day4").startsWith("12/19"));
        response.getJSONObject("hourly").remove("time");
        assertThrows(JSONException.class,()->Feed.merge(defaults,config.getJSONObject("refresh"),response,true));
        assertFalse(defaults.getBoolean("ready"));
    }
    @Test public void mapExternalFields() throws Exception {
        JSONObject f=new JSONObject("{url:'https://api.example.com/data',minutes:15,fields:{price:'items.0.value'}}");
        Feed.validate(f);
        JSONObject result=Feed.merge(new JSONObject(),f,new JSONObject("{items:[{value:42}]}"),false);
        assertEquals(42,result.getInt("price"));
        f.put("minutes",1);
        assertThrows(JSONException.class,()->Feed.validate(f));
        f.put("minutes",30).put("url","http://example.com");
        assertThrows(JSONException.class,()->Feed.validate(f));
    }
    @Test public void externalRoomWithRecordedResponse() throws Exception {
        byte[] bytes=Files.readAllBytes(Paths.get("../examples/Douliu-Live.json"));
        Pack p=Pack.parse(new ByteArrayInputStream(Pack.normalize(bytes)));
        JSONObject response=Pack.json(new java.util.Scanner(getClass().getResourceAsStream("/douliu.json"),"UTF-8").useDelimiter("\\A").next());
        JSONObject data=Feed.merge(p.data,p.card.refresh,response,false);
        Card card=new Card(p.config,data);
        assertEquals("16.8°",card.lines[0]);
        assertEquals("降雨 4%",card.details[3]);
        assertEquals("—°",p.card.lines[0]);
    }

    @Test public void bundleValidation() throws Exception {
        JSONObject bundle=new JSONObject("{widget:{version:1,id:'demo',template:'list_card',title:'Demo',rows:['a','b','c','d']},data:{},html:'<p>demo</p>'}");
        Pack p=Pack.parse(new ByteArrayInputStream(Pack.normalize(bundle.toString().getBytes("UTF-8"))));
        assertEquals("d",p.card.lines[3]);
        p.config.put("id","tasks");
        assertThrows(JSONException.class,()->Pack.parse(new ByteArrayInputStream(Pack.normalize(bundle.put("widget",p.config).toString().getBytes("UTF-8")))));
    }
}
