package dev.spacebox.widgettest;
import org.junit.Test;
import static org.junit.Assert.*;
public class PanelStyleTest {
    @Test public void original(){assertEquals(0xff123456,PanelStyle.color(0xff123456,0));}
    @Test public void black(){assertEquals(0xff000000,PanelStyle.color(0xff123456,PanelStyle.BLACK));}
    @Test public void preset(){assertEquals(0xa6000000,PanelStyle.color(0xff123456,PanelStyle.BLACK|35));}
    @Test public void slider(){
        for(int mode:new int[]{0,PanelStyle.BLACK}){
            for(int t=0;t<=100;t++){
                int color=PanelStyle.color(0xff123456,mode|t);
                assertEquals(t,PanelStyle.transparency(mode|t));
                assertEquals(Math.round(255*(100-t)/100f),color>>>24);
                assertEquals(mode==0?0x123456:0,color&0xffffff);
            }
        }
    }
}
