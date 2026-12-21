package dev.spacebox.widgettest;
import org.json.*;
import org.junit.Test;
import java.nio.file.*;
import static org.junit.Assert.*;

public class DisplayTest {
    private JSONObject bundle(String name)throws Exception{
        return Pack.json(new String(Files.readAllBytes(Paths.get("../examples/"+name+".json")),"UTF-8"));
    }
    private Card card(JSONObject obj)throws Exception{
        return new Card(obj.getJSONObject("widget"),obj.getJSONObject("data"));
    }
    @Test public void legacyKeepsColors()throws Exception{
        for(String n:new String[]{"dot_oxalis_scene","spark_lamp_works","muse_lake","Notes-list","Notes-metric"}){
            Card c=card(bundle(n));
            for(int opacity=0;opacity<=100;opacity++){
                int old=PanelStyle.BLACK|opacity;
                int s=Display.effective(old,c);
                assertEquals(c.sceneData==null?Display.TEXT:Display.MIXED,Display.mode(s));
                assertTrue(Display.show(s,Display.TITLE)&&Display.show(s,Display.TOOLS)&&Display.show(s,Display.TIME));
                assertEquals(PanelStyle.color(0xff143456,old),PanelStyle.color(0xff143456,s));
            }
        }
    }
    @Test public void modesAndIndependentSettings()throws Exception{
        JSONObject d=bundle("spark_lamp_works");
        for(String mode:new String[]{"text","art","overlay","mixed"}){
            d.getJSONObject("widget").put("display_mode",mode);
            Card c=card(d);
            int first=Display.effective(0,c),other=Display.choose(0,Display.TEXT);
            assertEquals(Display.parse(mode),Display.mode(first));
            assertEquals(Display.TEXT,Display.mode(Display.effective(other,c)));
            assertEquals(first,Display.effective(first,c));
        }
    }
    @Test public void hiddenControlsAndRecovery(){
        int art=Display.choose(35,Display.ART);
        int overlay=Display.choose(art,Display.OVERLAY);
        for(int f:new int[]{Display.TOOLS,Display.TIME,Display.TITLE}){
            assertFalse(Display.show(art,f));
            assertFalse(Display.show(overlay,f));
            assertTrue(Display.show(overlay^f,f));
            assertTrue(Display.show(Display.choose(art,Display.MIXED),f));
        }
        assertTrue(Display.full(art));assertFalse(Display.crop(art));
        assertTrue(Display.crop(art|Display.CROP));
        assertFalse(Display.crop(Display.choose(art|Display.CROP,Display.MIXED)));
    }
    @Test public void clearPreservesMode(){
        int old=Display.choose(128|35,Display.OVERLAY)|Display.CROP;
        int clear=Display.background(old,128|100);
        assertEquals(0,PanelStyle.color(0xff111111,clear));
        assertEquals(Display.OVERLAY,Display.mode(clear));
        assertTrue(Display.crop(clear));
        assertEquals(old,Display.background(clear,128|35));
    }
    @Test public void olderTemplatesStayText()throws Exception{
        int pure=Display.choose(100,Display.ART);
        Card c=card(bundle("Notes-list"));
        assertEquals(Display.TEXT,Display.mode(Display.effective(pure,c)));
        assertTrue(Display.show(Display.effective(pure,c),Display.TOOLS));
    }
    @Test public void invalidModesRejected()throws Exception{
        for(String n:new String[]{"dot_oxalis_scene","Notes-list","Notes-metric"}){
            JSONObject d=bundle(n);
            d.getJSONObject("widget").put("display_mode",n.equals("dot_oxalis_scene")?"other":"art");
            try{card(d);fail();}catch(JSONException expected){}
        }
    }
    @Test public void layoutResources()throws Exception{
        String full=new String(Files.readAllBytes(Paths.get("src/main/res/layout/scene_full.xml")),"UTF-8");
        assertFalse(full.contains("android:background="));
        assertTrue(full.contains("android:shadowColor="));
        for(String id:new String[]{"surface","panel","art","cropped","sceneInfo","controlRow","nextPage","styleButton","reload","heading","stamp"})
            assertTrue(full.contains("@+id/"+id+"\""));
    }
}
