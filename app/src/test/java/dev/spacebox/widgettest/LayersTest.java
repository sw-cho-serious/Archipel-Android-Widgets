package dev.spacebox.widgettest;

import org.json.*;
import java.nio.file.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class LayersTest {
    private static JSONObject file(String name)throws Exception{
        return Pack.json(new String(Files.readAllBytes(Paths.get("../examples/"+name+".json")),"UTF-8"));
    }
    private static Calendar time(int month,int hour){
        Calendar c=Calendar.getInstance(TimeZone.getTimeZone("Asia/Taipei"));
        c.clear();c.set(2026,month-1,14,hour,0);return c;
    }
    private static JSONObject mark()throws Exception{
        return new JSONObject().put("shape","rect").put("color","#ffaa55")
                .put("points",new JSONArray("[1,2,8,9]"));
    }
    private static Layers layers(JSONObject layer,JSONObject d)throws Exception{
        JSONObject sc=new JSONObject().put("kind","layers").put("layers",new JSONArray().put(layer));
        return new Layers(sc,d,time(12,19));
    }
    private static void rejected(JSONObject layer)throws Exception{
        try{layers(layer,new JSONObject());fail("accepted invalid layer");}catch(JSONException expected){}
    }
    @Test public void monthlyClock()throws Exception{
        JSONObject sc=file("muse_lake").getJSONObject("widget").getJSONObject("scene");
        for(int m=1;m<=12;m++){
            Layers l=new Layers(sc,new JSONObject(),time(m,6));
            assertEquals("冬冬春春春夏夏夏秋秋秋冬".substring(m-1,m),l.values.getString("_season"));
            assertFalse(l.values.getBoolean("_night"));
        }
        Layers l=new Layers(sc,new JSONObject().put("mode","秋").put("_night",false),time(12,19));
        assertEquals(1,l.values.getInt("_weekday"));assertEquals("秋",l.values.getString("_season"));
        assertTrue(l.values.getBoolean("_night"));
    }
    @Test public void factoryCountsAndSimulation()throws Exception{
        JSONObject root=file("spark_lamp_works"),data=root.getJSONObject("data"),w=root.getJSONObject("widget");
        Card c=new Card(w,data);
        assertEquals("資料 13 / 24",c.status);
        int off=c.cycle.page(2).layers.size();
        assertEquals(off+3*13,c.layers.size());
        assertEquals(off+3*24,c.cycle.page(1).layers.size());
        assertEquals(13,data.getInt("lights"));assertEquals("跟著資料",data.getString("mode"));
        assertTrue(c.cycle.matches("footer",0));
    }
    @Test public void capAndMissing()throws Exception{
        JSONObject layer=mark().put("repeat",new JSONObject().put("count","n").put("max",24));
        JSONObject d=new JSONObject();
        assertEquals(0,layers(layer,d).size());
        assertEquals(0,layers(layer,d.put("n",-1)).size());
        assertEquals(24,layers(layer,d.put("n",Integer.MAX_VALUE)).size());
        assertEquals(3,layers(layer,d.put("n",3.9)).size());
        assertEquals(0,layers(layer,d.put("n","3")).size());
    }
    @Test public void validation()throws Exception{
        rejected(mark().put("eval","test"));
        rejected(mark().put("color","#123"));
        rejected(mark().put("shape","script"));
        rejected(mark().put("points",new JSONArray("[1,2,-1,3]")));
        rejected(mark().put("repeat",new JSONObject().put("count",1).put("max",97)));
        rejected(mark().put("when",new JSONArray().put(new JSONObject().put("field","a").put("op","gt").put("value","abc"))));
    }
    @Test public void rejectExpansionBeforeDraw()throws Exception{
        JSONArray list=new JSONArray();
        for(int i=0;i<9;i++)list.put(mark().put("repeat",new JSONObject().put("count","n").put("max",96)));
        try{new Layers(new JSONObject().put("kind","layers").put("layers",list),new JSONObject(),time(6,16));fail();}
        catch(JSONException ex){assertTrue(ex.getMessage().contains("768"));}
    }
    @Test public void liveRainAndFog()throws Exception{
        JSONObject root=file("muse_lake"),w=root.getJSONObject("widget"),d=root.getJSONObject("data");
        JSONObject response=Pack.json(new String(Files.readAllBytes(Paths.get("src/test/resources/oxalis-response.json")),"UTF-8"));
        JSONObject fresh=Feed.merge(d,w.getJSONObject("refresh"),response,false);
        Layers base=new Layers(w.getJSONObject("scene"),d,time(3,9));
        Layers wet=new Layers(w.getJSONObject("scene"),fresh,time(3,9));
        assertEquals(base.size()+51,wet.size());
        assertEquals(14.8,wet.values.getDouble("temp"),.01);
    }
    @Test public void packedFilesAndSignatures()throws Exception{
        for(String n:new String[]{"muse_lake","spark_lamp_works","dot_oxalis_scene"}){
            JSONObject root=file(n);
            Inbox.Candidate one=new Inbox.Candidate(root.toString().getBytes("UTF-8"));
            assertNotNull(one.pack.card.sceneData);
            root.getJSONObject("data").put("lights",1);
            assertEquals(one.signature,new Inbox.Candidate(root.toString().getBytes("UTF-8")).signature);
            root.getJSONObject("widget").put("title","修改過");
            assertNotEquals(one.signature,new Inbox.Candidate(root.toString().getBytes("UTF-8")).signature);
        }
    }
}
