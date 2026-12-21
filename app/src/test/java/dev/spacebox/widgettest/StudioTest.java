package dev.spacebox.widgettest;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class StudioTest {
    private Pack demo(String id)throws Exception{
        byte[] source=Files.readAllBytes(Paths.get("src/main/assets/islands/"+id+".json"));
        return Pack.parse(new ByteArrayInputStream(Pack.normalize(source)));
    }
    @Test public void freshInstallAndRemoval(){
        List<String> ids=new ArrayList<>();
        Studio.addDemos(ids,Collections.emptySet());
        assertEquals(3,ids.size());
        Studio.addDemos(ids,Collections.emptySet());
        assertEquals(3,ids.size());
        String hidden=ids.remove(0);
        Studio.addDemos(ids,Collections.singleton(hidden));
        assertFalse(ids.contains(hidden));
        Studio.addDemos(ids,Collections.emptySet());
        assertTrue(ids.contains(hidden));
    }
    @Test public void exportAndReimport()throws Exception{
        for(String id:Studio.DEMOS){
            Pack original=demo(id);
            assertNull(original.card.refresh);
            assertEquals(id,original.card.id);
            assertFalse(original.card.worldWeather);
            assertEquals(5,original.config.getJSONObject("i18n").length());
            byte[] bytes=Studio.export(original);
            JSONObject raw=Pack.json(new String(bytes,"UTF-8"));
            assertEquals(3,raw.length());
            assertEquals(0,raw.getJSONObject("data").length());
            Pack copy=Pack.parse(new ByteArrayInputStream(Pack.normalize(bytes)));
            assertEquals(original.html,copy.html);
            assertEquals(original.config.toString(),copy.config.toString());
        }
    }
    @Test public void cityValidation()throws Exception{
        String[] result=CitySearch.option(new JSONObject("{name:'Kyoto',country:'Japan',latitude:35.01,longitude:135.76}"));
        assertEquals("Kyoto",result[1]);assertTrue(result[0].contains("Japan"));
        try{CitySearch.option(new JSONObject("{name:'Bad',latitude:91,longitude:0}"));fail();}catch(JSONException expected){}
    }
}
