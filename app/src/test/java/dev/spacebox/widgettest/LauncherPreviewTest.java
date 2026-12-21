package dev.spacebox.widgettest;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.File;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import java.io.DataInputStream;
import java.io.FileInputStream;

public class LauncherPreviewTest {
    private static Element root(String file)throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/res/"+file)).getDocumentElement();
    }
    @Test public void modernAndLegacyPickersShowTheSameIsland() throws Exception {
        Element provider=root("xml/space.xml");
        String resource=provider.getAttribute("android:previewImage");
        assertEquals("@drawable/island_preview",resource);
        assertEquals("@layout/island_preview",provider.getAttribute("android:previewLayout"));
        assertEquals("@layout/island_preview",provider.getAttribute("android:initialLayout"));
        Element view=root("layout/island_preview.xml");
        assertEquals("ImageView",view.getTagName());
        assertEquals("fitCenter",view.getAttribute("android:scaleType"));
        assertEquals(resource,view.getAttribute("android:src"));
        try(DataInputStream png=new DataInputStream(new FileInputStream("src/main/res/drawable-xhdpi/island_preview.png"))){
            assertEquals(0x89504e470d0a1a0aL,png.readLong());
            assertEquals(13,png.readInt());
            assertEquals(0x49484452,png.readInt());
            assertEquals(720,png.readInt());
            assertEquals(400,png.readInt());
        }
    }
}
