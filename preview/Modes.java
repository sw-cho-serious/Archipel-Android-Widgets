package dev.spacebox.widgettest;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.*;
import org.json.JSONObject;

/** Layout illustration only. RoomArt geometry is shared with the installed widget. */
public final class Modes {
    static void text(Graphics2D g,String label,int x,int y,int size,int color){
        g.setFont(new Font(label.contains("↻")?"DejaVu Sans":"Noto Sans CJK TC",Font.BOLD,size));
        g.setColor(new Color(0x66000000,true));g.drawString(label,x,y+2);
        g.setColor(new Color(color));g.drawString(label,x,y);
    }
    public static void main(String[] args)throws Exception{
        BufferedImage out=new BufferedImage(1540,1030,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x101a25));g.fillRect(0,0,1540,1030);
        Calendar t=Calendar.getInstance();t.set(2026,11,20,21,0);
        Oxalis state=new Oxalis(new JSONObject().put("precipitation",.4).put("humidity",90).put("rain_prob_tomorrow",60),t);
        for(int m=0;m<4;m++){
            int x=36+(m%2)*752,y=94+(m/2)*498;
            text(g,"0"+(m+1)+"   "+Display.labels[m],x,y-28,30,0x95eed2);
            Graphics2D p=(Graphics2D)g.create(x,y,714,397);
            p.clip(new java.awt.geom.RoundRectangle2D.Double(0,0,714,397,42,42));
            p.setPaint(new GradientPaint(0,0,new Color(0xebc4a1),540,405,new Color(0x586886)));
            p.fillRect(0,0,714,397);
            p.setColor(new Color(0x4483939c,true));p.fillOval(-90,166,930,540);
            if(m<2){p.setColor(new Color(0xb2172333,true));p.fillRect(0,0,714,397);}
            if(m!=Display.TEXT){
                Graphics2D a=(Graphics2D)p.create();
                if(m==Display.MIXED){a.translate(10,35);a.scale(.565,.565);}
                else {a.translate(71,0);a.scale(.794,.794);}
                new Preview(a).draw(state);a.dispose();
            }
            if(m<2){
                boolean mix=m==0;
                int left=mix?435:42;
                text(p,"›       ◐       ↻",left,60,32,0xa5f1be);
                text(p,"酢漿草天氣房",left,142,mix?31:35,0xa5f1be);
                text(p,"週日 · 7 支  14.8°",left,216,mix?28:44,0xffffff);
                text(p,"更新 12/20 21:00",left,294,21,0xdce8ed);
                text(p,"週五開始開花，週日兩朵。",202,371,25,0xffffff);
            } else if(m==Display.OVERLAY)text(p,"週日 · 7 支  14.8°",20,377,27,0xffffff);
            p.dispose();
        }
        g.dispose();ImageIO.write(out,"png",new File(args[0]));
    }
}
