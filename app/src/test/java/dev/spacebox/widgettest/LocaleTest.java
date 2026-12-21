package dev.spacebox.widgettest;
import org.json.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

public class LocaleTest {
    @After public void restore(){Lang.select("zh-Hant",Locale.TAIWAN);}
    @Test public void systemAndOverride(){
        assertEquals("en",Lang.resolve("",Locale.GERMAN));
        assertEquals("fr",Lang.resolve("",Locale.CANADA_FRENCH));
        assertEquals("zh-Hant",Lang.resolve("",Locale.TAIWAN));
        assertEquals("ko",Lang.resolve("ko",Locale.US));
        assertEquals("ja",Lang.resolve("",Locale.JAPAN));
    }
    @Test public void titlesAndMissingValues()throws Exception{
        JSONObject config=new JSONObject("{i18n:{ja:'日本語',en:'Example'}}");
        assertEquals("日本語",Lang.title(config,"Original","ja"));
        assertEquals("Original",Lang.title(config,"Original","ko"));
        assertEquals("Original",Lang.title(new JSONObject(),"Original","en"));
    }
    @Test public void realPack()throws Exception{
        byte[] raw=Files.readAllBytes(Paths.get("../examples/starport.json"));
        String[] titles={"Starport Observatory","星港觀測站","星港観測所","별빛 관측소","Observatoire stellaire"};
        for(int n=0;n<5;n++){
            Lang.select(Lang.tags[n],Locale.US);
            Pack p=Pack.parse(new ByteArrayInputStream(Pack.normalize(raw)));
            assertEquals(titles[n],p.card.title);
            assertEquals("archipel_starport",p.card.id);
            assertEquals("星港觀測站",p.card.sourceTitle);
        }
    }
    @Test public void catalog()throws Exception{
        String dictionary=new String(Files.readAllBytes(Paths.get("src/main/assets/strings.psv")),"UTF-8");
        Lang.load(dictionary);
        Set<String> keys=new HashSet<>();
        for(String row:dictionary.split("\n")){
            String[] fields=row.split("\\|",-1);
            assertTrue(row,keys.add(fields[0]));
            assertEquals(5,fields.length);
            for(String field:fields){
                assertFalse(field.trim().isEmpty());
                assertFalse(field.matches(".*['`<>\\\\\\\"]+.*"));
            }
        }
        for(String lang:Lang.tags){
            Lang.select(lang,Locale.US);
            for(String row:dictionary.split("\n")){
                String[] fields=row.split("\\|",-1);
                assertEquals(fields[lang.equals("zh-Hant")?0:lang.equals("en")?1:Arrays.asList(Lang.tags).indexOf(lang)],Lang.t(fields[0]));
            }
        }
    }
    @Test public void cityUsesForecastTimeZone()throws Exception{
        JSONObject refresh=Pack.json(new String(Files.readAllBytes(Paths.get("src/main/assets/weather/widget.json")),"UTF-8")).getJSONObject("refresh");
        Feed.location(refresh,"-33.87","151.21");
        Feed.validate(refresh);
        String url=refresh.getString("url");
        assertTrue(url.contains("latitude=-33.87&longitude=151.21&"));
        assertTrue(url.contains("timezone=auto"));
        assertFalse(url.contains("Taipei"));
    }
    @Test public void rejectsCodeOrObjectInTitleMap()throws Exception{
        JSONObject cfg=new JSONObject("{id:'demo',version:1,template:'metric_card',title:'Demo',value:'1'}");
        for(Object value:new Object[]{new JSONObject(),"{{value}}","  ","a\nb"}){
            cfg.put("i18n",new JSONObject().put("en",value));
            try{new Card(cfg,new JSONObject());fail();}catch(JSONException expected){}
        }
    }
}
