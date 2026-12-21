package dev.spacebox.widgettest;
import static org.junit.Assert.*;
import org.junit.Test;

public class DetailColorTest {
    @Test public void colorsFromArtwork(){
        assertEquals(0xff101a30,DetailColor.parse("\"rgb(16, 26, 48)\"",0));
        assertEquals(0xff16241c,DetailColor.parse("\"rgb(22,36,28)\"",0));
        assertEquals(0xffffffff,DetailColor.parse("\"rgb(255, 255, 255)\"",0));
    }
    @Test public void keepCardColorForTransparentOrInvalidValues(){
        for(String value:new String[]{null,"null","\"rgba(0,0,0,0)\"","\"rgb(256,0,0)\"","{}","\"rgb(1,2,3)extra\""})
            assertEquals(0xff162239,DetailColor.parse(value,0xff162239));
    }
}
