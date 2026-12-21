package dev.spacebox.widgettest;

import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Calendar;

public class MapLayerTest {
    private JSONObject mark() throws Exception {
        return new JSONObject("{shape:'circle',points:[600,100,36],color:'#FFE37A'}");
    }
    private JSONObject scene(int n)throws Exception{
        JSONArray items=new JSONArray();
        for(int i=0;i<n;i++)items.put(mark());
        return new JSONObject().put("kind","layers").put("layers",items);
    }
    private Layers build(JSONObject input,String id)throws Exception{
        return new Layers(input,new JSONObject(),Calendar.getInstance(),id);
    }
    @Test public void omitOnlyForMap()throws Exception{
        JSONObject s=scene(2);
        s.getJSONArray("layers").getJSONObject(0).put("scope","widget");
        String original=s.toString();
        assertEquals(2,build(s,null).size());
        assertEquals(1,build(s,"test").size());
        assertEquals(original,s.toString());
    }
    @Test public void legacySkyAndExplicitOverride()throws Exception{
        JSONObject s=scene(10);
        assertEquals(10,build(s,"unrelated").size());
        assertEquals(3,build(s,"desktop_forest").size());
        assertEquals(10,build(s,null).size());
        s.getJSONArray("layers").getJSONObject(0).put("scope","all");
        assertEquals(10,build(s,"desktop_forest").size());
    }
    @Test public void invalidScopeOrInvalidHiddenMarkRejected()throws Exception{
        JSONObject s=scene(2);
        JSONObject l=s.getJSONArray("layers").getJSONObject(0);
        l.put("scope","skip");
        assertThrows(JSONException.class,()->build(s,"a"));
        l.put("scope","widget").put("points",new JSONArray("[2,2,-1]"));
        assertThrows(JSONException.class,()->build(s,"a"));
    }
}
