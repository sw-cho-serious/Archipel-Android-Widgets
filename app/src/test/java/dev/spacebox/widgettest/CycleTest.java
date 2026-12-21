package dev.spacebox.widgettest;
import org.json.*;
import org.junit.Test;
import java.nio.file.*;
import java.io.*;
import static org.junit.Assert.*;

public class CycleTest {
    JSONObject sample(String mode)throws Exception{
        return new JSONObject(new String(Files.readAllBytes(Paths.get("../examples/Notes-"+mode+".json")),"UTF-8"));
    }
    Inbox.Candidate read(JSONObject obj)throws Exception{
        return new Inbox.Candidate(obj.toString().getBytes("UTF-8"));
    }
    @Test public void listAndIsolation() throws Exception {
        Pack p=read(sample("list")).pack;
        Cycle c=p.card.cycle;
        assertTrue(c.matches("rows",0));
        assertEquals(p.data.getJSONArray("quotes").getString(0),p.card.lines[0]);
        assertEquals(p.data.getJSONArray("quotes").getString(1),c.page(1).lines[0]);
        assertEquals("今天也可以慢慢來。",p.data.getString("quote"));
        assertEquals(0,c.next(2,0));
        assertEquals(1,c.normalize(7));
        assertNotEquals(Cycle.key(1,"a"),Cycle.key(2,"a"));
        assertNotEquals(Cycle.key(1,"a"),Cycle.key(1,"b"));
        assertEquals(c.page(0).lines[0],p.card.lines[0]);
    }
    @Test public void metric() throws Exception {
        JSONObject obj=sample("metric");
        obj.getJSONObject("widget").put("details",new JSONArray().put("文字 {{quote}}"));
        Card card=read(obj).pack.card;
        Cycle c=card.cycle;
        assertTrue(c.matches("subtitle",0));
        assertTrue(c.matches("details",0));
        assertFalse(c.matches("summary",0));
        assertEquals(card.lines[0],c.page(2).lines[0]);
        assertNotEquals(card.lines[1],c.page(2).lines[1]);
    }
    @Test public void missingOrEmpty() throws Exception {
        JSONObject obj=sample("list"),d=obj.getJSONObject("data");
        for(Object value:new Object[]{null,new JSONArray(),new JSONArray().put(42),"invalid"}){
            d.put("quotes",value);
            Card card=read(obj).pack.card;
            assertNull(card.cycle);
            assertEquals(d.getString("quote"),card.lines[0]);
        }
    }
    @Test public void approval() throws Exception {
        JSONObject obj=sample("list");
        Inbox.Candidate old=read(obj);
        JSONObject receipt=new JSONObject().put("trusted",true).put("fileId","same").put("signature",old.signature);
        JSONObject row=new JSONObject().put("fileId","same").put("id",old.pack.card.id);
        obj.getJSONObject("data").put("quotes",new JSONArray().put("更新"));
        Inbox.Candidate updated=read(obj);
        assertTrue(Inbox.canAuto(receipt,row,updated));
        assertEquals(0,updated.pack.card.cycle.next(2,0));
        obj.getJSONObject("widget").remove("cycle");
        assertFalse(Inbox.canAuto(receipt,row,read(obj)));
    }
    @Test public void oldZips() throws Exception {
        for(String suffix:new String[]{"","-list"}){
            try(InputStream in=getClass().getResourceAsStream("/Space-sunset"+suffix+".zip")){
                Pack p=Pack.parse(in);
                assertNull(p.card.cycle);
                assertEquals(suffix.isEmpty(),p.card.metric);
                if(!p.card.metric)assertEquals("#sunset",p.card.links[1]);
                assertTrue(p.card.lines[0].contains(p.data.getString(p.card.metric?"time":"arrive")));
            }
        }
    }
    @Test public void datesStayTogether() throws Exception {
        JSONObject cfg=new JSONObject(new String(Files.readAllBytes(Paths.get("src/main/assets/weather/widget.json")),"UTF-8"));
        JSONObject d=new JSONObject(new String(Files.readAllBytes(Paths.get("src/main/assets/weather/data.json")),"UTF-8"));
        assertNull(Cycle.weather(cfg,d));
        JSONArray days=new JSONArray();
        for(int i=0;i<=4;i++)days.put(new JSONObject().put("low",10+i).put("high",20+i).put("date","01/0"+(i+1)).put("sky","陰").put("rain",i*20));
        d.put("ready",true).put("days",days).put("temp",15);
        Cycle c=Cycle.weather(cfg,d);
        Card next=c.page(c.next(0,1));
        assertEquals("11–21°",next.lines[0]);
        assertEquals("01/02  陰",next.lines[1]);
        assertEquals("降雨機率 20%",next.lines[2]);
        assertEquals("15°",c.page(c.next(1,1)).lines[0]);
        assertEquals(0,c.next(4,0));
    }
}
