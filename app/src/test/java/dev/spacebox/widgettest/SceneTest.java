package dev.spacebox.widgettest;

import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class SceneTest {
    static Calendar clock(int date,int h,int m){
        Calendar t=Calendar.getInstance(TimeZone.getTimeZone("Asia/Taipei"));
        t.clear();t.set(2026,11,date,h,m);
        return t;
    }
    static JSONObject sample()throws Exception{
        return new JSONObject(new String(Files.readAllBytes(Paths.get("../examples/dot_oxalis_scene.json")),"UTF-8"));
    }
    @Test public void allWeekAndMidnight(){
        Calendar t=clock(14,0,0);
        for(int day=1;day<=7;day++){
            Oxalis s=new Oxalis(new JSONObject(),t);
            assertEquals(day,s.stems);
            assertEquals(day<5?0:day==7?2:1,s.flowers);
            t.add(Calendar.DATE,1);
        }
        assertEquals(1,new Oxalis(new JSONObject(),t).stems);
    }
    @Test public void glass()throws Exception{
        JSONObject d=new JSONObject().put("humidity",79).put("rain_prob_tomorrow",49);
        Calendar t=clock(20,10,0);
        Oxalis s=new Oxalis(d,t);
        assertFalse(s.raining);assertFalse(s.umbrella);assertEquals(0,s.fog,0);
        s=new Oxalis(d.put("weather_code",53).put("humidity",80).put("rain_prob_tomorrow",50),t);
        assertTrue(s.raining && s.umbrella && s.fog>0);
        s=new Oxalis(d.put("weather_code",0).put("precipitation",.1).put("humidity",100),t);
        assertTrue(s.raining);assertEquals(.34,s.fog,.001);
    }
    @Test public void sunAndFolds()throws Exception{
        JSONObject d=sample().getJSONObject("data").put("sunset","2026-12-20T17:30").put("uv_max",5);
        assertTrue(new Oxalis(d,clock(14,7,0)).rays);
        assertEquals(0,new Oxalis(d,clock(14,7,0)).fold,0);
        assertEquals(1,new Oxalis(d,clock(14,6,59)).fold,0);
        assertEquals(.5,new Oxalis(d,clock(14,18,0)).fold,.01);
        assertEquals(1,new Oxalis(d,clock(14,19,0)).fold,0);
        assertEquals(Oxalis.Sky.BLUE,new Oxalis(d,clock(14,16,30)).sky);
        assertEquals(Oxalis.Sky.NIGHT,new Oxalis(d,clock(14,18,31)).sky);
        assertFalse(new Oxalis(d.put("uv_max",4.9),clock(14,12,0)).rays);
        assertEquals(Oxalis.Sky.NIGHT,new Oxalis(new JSONObject().put("is_day",0),clock(14,12,0)).sky);
    }
    @Test public void moon(){
        Calendar t=clock(14,0,0);
        t.setTimeInMillis(947182440000L);
        assertEquals(0,new Oxalis(new JSONObject(),t).illumination,.0001);
        t.setTimeInMillis(t.getTimeInMillis()+Math.round(29.53058867*43200000));
        assertEquals(1,new Oxalis(new JSONObject(),t).illumination,.0001);
    }
    @Test public void missingAndUnknown()throws Exception{
        JSONObject w=sample().getJSONObject("widget").put("footer","斗六 {{temp}}°");
        Card c=new Card(w,new JSONObject());
        assertNotNull(c.sceneData);assertEquals("斗六 —°",c.lines[0]);
        w.getJSONObject("scene").put("kind","future");
        c=new Card(w,new JSONObject());
        assertNull(c.sceneData);assertFalse(c.metric);assertEquals("斗六 —°",c.lines[0]);
        w.put("rows",new JSONArray().put("備用 {{info}}"));
        assertEquals("備用 —",new Card(w,new JSONObject()).lines[0]);
    }
    @Test public void refreshAndCycle()throws Exception{
        Inbox.Candidate q=new Inbox.Candidate(sample().toString().getBytes("UTF-8"));
        Card card=q.pack.card;
        assertNotNull(card.sceneData);
        assertEquals(60,card.refresh.getInt("minutes"));
        assertTrue(card.cycle.matches("footer",0));
        assertNotEquals(card.lines[0],card.cycle.page(1).lines[0]);
        JSONObject f=new JSONObject().put("fields",new JSONObject().put("humidity","h").put("precipitation","p").put("weather_code","c"));
        Calendar t=clock(20,12,0);
        for(int i=0;i<=1;i++){
            JSONObject fresh=Feed.merge(q.pack.data,f,new JSONObject().put("h",60+i*40).put("p",i).put("c",0),false);
            Oxalis s=new Oxalis(new Card(q.pack.config,fresh).sceneData,t);
            assertEquals(i==1,s.raining);assertEquals(i==1,s.fog>0);
        }
    }
    @Test public void realForecastSnapshot()throws Exception{
        JSONObject input=sample();
        JSONObject config=input.getJSONObject("widget");
        JSONObject response=new JSONObject(new String(Files.readAllBytes(Paths.get("src/test/resources/oxalis-response.json")),"UTF-8"));
        JSONObject merged=Feed.merge(input.getJSONObject("data"),config.getJSONObject("refresh"),response,false);
        Oxalis state=new Oxalis(new Card(config,merged).sceneData,clock(20,2,30));
        assertTrue(state.raining);
        assertTrue(state.fog>0);
        assertFalse(state.umbrella);
        assertEquals(7,state.stems);
        assertEquals("14.8°",state.temp);
    }
    @Test public void localCompatibilityFixtures()throws Exception{
        String folder=System.getenv("SPACE_FIXTURES");
        org.junit.Assume.assumeNotNull(folder);
        for(String filename:new String[]{"baishuihu_marine.zip","dotline_daily_quote.json","dot_oxalis.json"}){
            Card c=new Inbox.Candidate(Files.readAllBytes(Paths.get(folder,filename))).pack.card;
            assertNull(c.sceneData);assertFalse(c.title.isEmpty());
            assertFalse(c.lines[0].isEmpty());
            System.out.println(filename+" "+c.kind());
        }
    }
}
